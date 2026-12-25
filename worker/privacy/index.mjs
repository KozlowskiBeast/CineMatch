import { identity, store } from './store.mjs'
import { check, Refused } from './room.mjs'

const hours = n => n*3600000
const time = ms=>({timestampValue:new Date(ms).toISOString()})
const text = stringValue=>({stringValue})
const older = ms=>['expires','LESS_THAN_OR_EQUAL',{integerValue:String(ms)}]
const contains = id=>['members','ARRAY_CONTAINS',text(id)]
const response=status=>Response.json({status},{status,headers:{'Cache-Control':'no-store'}})
function removeDoc(doc) { return {delete:doc.name,currentDocument:{updateTime:doc.updateTime}} }
function removeRoom(db,doc) {
  const code=doc.name.split('/').pop()
  return [removeDoc(doc),db.drop('privateRooms/'+code)]
}

// Each pass is bounded. An interrupted purge is safe to resume from its job.
export async function purge(db,id) {
  check(/^[A-Za-z0-9]{10,128}$/.test(id))
  const profile='profiles/'+id
  const user='users/'+id
  const fields=(await db.get(profile))?.fields
  const ops=[db.drop('presence/'+id),db.drop(profile)]
  const code=fields?.code?.stringValue
  if (code && /^[A-Z2-9]{8}$/.test(code)) {
    const ref='friendCodes/'+code
    const codeDoc=await db.get(ref)
    if(codeDoc?.fields.owner.stringValue===id)ops.push(removeDoc(codeDoc))
  }
  await db.commit(ops)
  for(const [name,where,parent,all] of [
    ['library',null,user],['preferences',null,user],['matchHistory',null,user],
    ['inbox',null,profile],['blocks',null,profile],['links',contains(id)],
    ['roomSecrets',contains(id)],['inbox',['sender','EQUAL',text(id)],'',true]
  ]){
    const docs=await db.query(name,where,parent,all,100)
    if(docs.length)await db.commit(docs.flatMap(doc=>name==='roomSecrets'?removeRoom(db,doc):[removeDoc(doc)]))
    if(docs.length===100)return false
  }
  return true
}
export async function cleanup(db,now) {
  const rooms=await db.query('roomSecrets',older(now))
  if(rooms.length)await db.commit(rooms.flatMap(doc=>removeRoom(db,doc)))
  for(const name of ['groupRooms','rooms']){
    const legacy=await db.query(name,['created','LESS_THAN_OR_EQUAL',time(now-hours(2))])
    if(legacy.length)await db.commit(legacy.map(removeDoc))
  }
  const jobs=await db.query('deletions',older(now),'',false,2)
  for(const job of jobs) {
    const id=job.name.split('/').pop()
    if(await purge(db,id))await db.commit([removeDoc(job)])
  }
  const inbox=await db.query('inbox',['sent','LESS_THAN_OR_EQUAL',time(now-hours(24*30))],'',true)
  if(inbox.length)await db.commit(inbox.map(removeDoc))
}

export async function erase(db,auth,token,env) {
  check(auth.recent || auth.anonymous,401)
  const id=auth.uid
  const path='deletions/'+id
  // The job is persisted before the account disappears. Only confirmed jobs run.
  const lock=db.put(path,{pending:true,requestedAt:Date.now()})
  const previous=await db.get(path)
  if(previous){
    const requested=Number(previous.fields?.requestedAt?.integerValue)
    check(previous.fields?.pending?.booleanValue===true && !previous.fields.expires &&
      Number.isSafeInteger(requested) && requested>0 && Date.now()-requested>=120000,409)
  }
  lock.currentDocument=previous?{updateTime:previous.updateTime}:{exists:false}
  const result=await db.commit([lock])
  const version=result.writeResults?.[0]?.updateTime
  check(version,503)
  try {
    await identity(env,token,'delete')
  }catch(e){
    if(e instanceof Refused && e.status===401 && !previous)
      await db.commit([{...db.drop(path),currentDocument:{updateTime:version}}])
    throw e
  }
  const record=db.put(path,{expires:Date.now()+hours(2)})
  record.currentDocument={updateTime:version}
  for(let retry=0;retry<3;retry++){
    try { await db.commit([record]);break }
    catch(e){ if(retry===2)throw e }
  }
  try { await purge(db,id) } catch { /* scheduled retry after session expiry */ }
}

export default {
  async fetch(req,env) {
    try {
      const path=new URL(req.url).pathname
      check(req.method==='POST' && ['/room','/account/delete'].includes(path),404)
      check(env.LIMIT && env.FIRESTORE_SERVICE && env.FIREBASE_WEB_KEY,503)
      check((await env.LIMIT.limit({key:req.headers.get('CF-Connecting-IP') || 'unknown'})).success,429)
      check(req.headers.get('content-type')?.startsWith('application/json'),415)
      check(Number(req.headers.get('content-length') ?? Infinity)<=64000,413)
      const token=req.headers.get('authorization')?.match(/^Bearer (\S+)$/)?.[1]
      const auth=await identity(env,token)
      const cmd=await req.json()
      const db=await store(env)
      if(path==='/account/delete'){
        check(cmd.confirm===auth.uid)
        await erase(db,auth,token,env)
      } else {
        check(!await db.get('deletions/'+auth.uid),403)
        await db.room(cmd.code,auth.uid,cmd)
      }
      return response(200)
    }catch(e){return response(e instanceof Refused?e.status:503)}
  },
  async scheduled(_event,env){ await cleanup(await store(env),Date.now()) }
}
