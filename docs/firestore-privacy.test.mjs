import test from 'node:test'
import assert from 'node:assert/strict'
import {randomUUID, randomInt} from 'node:crypto'
import {client} from '../worker/privacy/store.mjs'
import {cleanup,purge,erase} from '../worker/privacy/index.mjs'

const project='demo-cinematch'
const prefix='projects/'+project+'/databases/(default)/documents'
const url='http://127.0.0.1:18281/v1/'+prefix
const db=client(url,prefix,'owner')
const uid=()=>randomUUID().replaceAll('-','')
const enc=v=>Buffer.from(JSON.stringify(v)).toString('base64url')
function token(id){
  const iat=Math.floor(Date.now()/1000)
  const jwt=enc({alg:'none',typ:'JWT'})+'.'+enc({sub:id,user_id:id,iat,exp:iat+3600,auth_time:iat,
    aud:project,iss:'https://securetoken.google.com/'+project,firebase:{sign_in_provider:'password'}})+'.'
  return jwt
}
async function access(id,path,status,data){
  const jwt=token(id)
  const response=await fetch(url+'/'+path,{headers:{Authorization:'Bearer '+jwt,'Content-Type':'application/json'},
    method:data?'PATCH':'GET',body:data?JSON.stringify(db.put(path,data).update):undefined})
  assert.equal(response.status,status,path)
}
const create={action:'create',deck:[{id:7,title:'Title',type:'MOVIE',rating:7}],name:'Host',majority:false}
test('room snapshots are member-only, concurrent votes are counted once',async()=>{
  const code=String(randomInt(100000,1000000)),a=uid(),b=uid(),c=uid()
  const path='privateRooms/'+code,secret='roomSecrets/'+code
  await db.room(code,a,create)
  await db.room(code,b,{action:'join',name:'Other'})
  const expires=Number((await db.get(path)).fields.expires.integerValue)
  const cmd={expires,number:1}
  await db.room(code,a,{...cmd,action:'start'})
  await access(a,path,200)
  await access(b,path,200)
  await access(c,path,403)
  await access(a,secret,403)
  await access(b,secret,403)
  await access(a,path,403,{result:'[0]'})
  const vote={...cmd,action:'vote',yes:true,index:0}
  await Promise.all([db.room(code,a,vote),db.room(code,b,vote)])
  const result=(await db.get(path)).fields
  assert.equal(result.result.stringValue,'[0]')
  assert.equal(result.ballots,undefined)
  assert.deepEqual(JSON.parse((await db.get(secret)).fields.state.stringValue).ballots,{})
  await db.room(code,a,{...cmd,action:'close'})
  assert.equal(await db.get(path),null)
  assert.equal(await db.get(secret),null)
})
test('blocks prevent invitations in both directions and hide presence',async()=>{
  const a=uid(),b=uid(),link='links/'+a+'_'+b,block='profiles/'+a+'/blocks/'+b
  const invite={members:[a,b],accepted:false}
  await access(a,link,200,invite)
  await access(b,link,200,{...invite,accepted:true})
  await access(a,'presence/'+a,200,{hidden:true})
  await access(b,'presence/'+a,200)
  await access(a,block,200,{label:'Test'})
  await access(b,block,403)
  await access(b,'presence/'+a,403)
  await db.commit([db.drop(link)])
  await access(a,link,403,invite)
  await access(b,link,403,{members:[b,a],accepted:false})
})
test('purge removes own content, membership and sent notices, not other libraries',async()=>{
  const a=uid(),b=uid()
  const own=['users/'+a+'/library/movie_7','profiles/'+a+'/blocks/'+b,'presence/'+a]
  const other='users/'+b+'/library/movie_7'
  const sent='profiles/'+b+'/inbox/'+a+'_room'
  await db.commit([...own.map(p=>db.put(p,{test:1})),db.put(other,{test:2}),db.put(sent,{sender:a}),
    db.put('links/'+a+'_'+b,{members:[a,b],accepted:true})])
  assert.ok(await purge(db,a))
  for(const path of [...own,sent,'links/'+a+'_'+b])assert.equal(await db.get(path),null)
  assert.ok(await db.get(other))
  await db.commit([db.put('deletions/'+a,{pending:true})])
  await access(a,'users/'+a+'/library/movie_7',403)
})
test('scheduled cleanup expires both copies of a room',async()=>{
  const code=String(randomInt(100000,1000000))
  await db.room(code,uid(),create)
  await cleanup(db,Date.now()+7200001)
  assert.equal(await db.get('privateRooms/'+code),null)
  assert.equal(await db.get('roomSecrets/'+code),null)
})

test('only a new authenticated deletion can resume an interrupted request',async t=>{
  const id=uid(), path='deletions/'+id, profile='profiles/'+id
  const auth={uid:id,recent:true}
  const real=globalThis.fetch
  let status=503
  t.mock.method(globalThis,'fetch',(target,options)=>{
    if(!String(target).startsWith('https://identitytoolkit.googleapis.com/'))return real(target,options)
    return Response.json({error:{message:'INVALID_ID_TOKEN'}},{status})
  })
  const run=()=>erase(db,auth,'fake',{})
  await db.commit([db.put(profile,{name:'test'})])
  await assert.rejects(erase(db,{uid:id,recent:false},'fake',{}),{status:401})
  assert.equal(await db.get(path),null)
  status=400
  await assert.rejects(run(),{status:401})
  assert.equal(await db.get(path),null)
  status=503
  await assert.rejects(run(),{status:503})
  assert.ok((await db.get(path)).fields.pending.booleanValue)
  await assert.rejects(run(),{status:409})
  await db.commit([db.put(path,{pending:true,requestedAt:Date.now()-180000})])
  assert.ok(await db.get(profile))
  status=200
  await run()
  assert.equal(await db.get(profile),null)
  assert.ok((await db.get(path)).fields.expires)
  await assert.rejects(run(),{status:409})
})

test('inbox cursor reads older notices with equal timestamps only for the owner', async()=>{
  const id=uid(), parent='profiles/'+id
  const sent={timestampValue:'2026-01-01T10:00:00Z'}
  await db.commit(Array.from({length:53},(_,i)=>{
    const write=db.put(parent+'/inbox/msg'+i,{})
    write.update.fields.sent=sent
    return write
  }))
  async function page(user,after,status){
    const query={from:[{collectionId:'inbox'}],limit:50,orderBy:[
      {field:{fieldPath:'sent'},direction:'DESCENDING'},
      {field:{fieldPath:'__name__'},direction:'DESCENDING'}]}
    if(after)query.startAt={values:[sent,{referenceValue:after}],before:false}
    const result=await fetch(url+'/'+parent+':runQuery',{method:'POST',
      headers:{Authorization:'Bearer '+token(user),'Content-Type':'application/json'},
      body:JSON.stringify({structuredQuery:query})})
    assert.equal(result.status,status,result.status===status?undefined:await result.text())
    if(result.ok)return (await result.json()).map(row=>row.document.name)
  }
  const first=await page(id,null,200)
  assert.equal(first.length,50)
  const rest=await page(id,first.at(-1),200)
  assert.equal(rest.length,3)
  assert.equal(new Set([...first,...rest]).size,53)
  await page(uid(),first.at(-1),403)
})

test('room code cannot bypass a block by either side, including a non-host',async()=>{
  const a=uid(),b=uid(),c=uid(),code=String(randomInt(100000,1000000))
  const join={action:'join',name:'Player'}
  await db.room(code,a,create)
  await db.room(code,b,join)
  for(const [from,to] of [[b,c],[c,b],[a,c]]) {
    const path='profiles/'+from+'/blocks/'+to
    await db.commit([db.put(path,{label:'Test'})])
    await assert.rejects(db.room(code,c,join),{status:403})
    await access(c,'privateRooms/'+code,403)
    assert.equal(JSON.parse((await db.get('roomSecrets/'+code)).fields.state.stringValue).names[c],undefined)
    await db.commit([db.drop(path)])
  }
  await db.room(code,c,join)
  await access(c,'privateRooms/'+code,200)
  await db.commit([db.drop('roomSecrets/'+code),db.drop('privateRooms/'+code)])
})

test('contacts beyond the first hundred are available only to members',async()=>{
  const id=uid()
  await db.commit(Array.from({length:103},()=>{
    const friend=uid()
    return db.put('links/'+id+'_'+friend,{members:[id,friend],accepted:true})
  }))
  async function links(user,after,status){
    const query={from:[{collectionId:'links'}],limit:100,
      orderBy:[{field:{fieldPath:'__name__'},direction:'ASCENDING'}],where:{fieldFilter:{
      field:{fieldPath:'members'},op:'ARRAY_CONTAINS',value:{stringValue:id}}}}
    if(after)query.startAt={values:[{referenceValue:after}],before:false}
    const result=await fetch(url+':runQuery',{method:'POST',
      headers:{Authorization:'Bearer '+token(user),'Content-Type':'application/json'},
      body:JSON.stringify({structuredQuery:query})})
    assert.equal(result.status,status,result.status===status?undefined:await result.text())
    if(result.ok)return (await result.json()).map(row=>row.document.name)
  }
  const first=await links(id,null,200)
  assert.equal(first.length,100)
  const rest=await links(id,first.at(-1),200)
  assert.equal(rest.length,3)
  assert.equal(new Set([...first,...rest]).size,103)
  await links(uid(),first.at(-1),403)
})
