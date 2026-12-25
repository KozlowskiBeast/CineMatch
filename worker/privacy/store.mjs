import {check, Refused, change, view} from './room.mjs'
const project = 'cinematch-985c3'
const base = 'projects/'+project+'/databases/(default)/documents'
const enc = new TextEncoder()
const b64 = bytes => btoa(String.fromCharCode(...bytes)).replaceAll('+','-').replaceAll('/','_').replace(/=+$/,'')
const encode = value => b64(enc.encode(JSON.stringify(value)))
let cache
async function serviceToken(env) {
  const now = Math.floor(Date.now()/1000)
  if (cache && now < cache.until) return cache.token
  const service = JSON.parse(env.FIRESTORE_SERVICE)
  check(service.project_id === project,503)
  const endpoint = 'https://oauth2.googleapis.com/token'
  const head = encode({alg:'RS256',typ:'JWT'})+'.'+encode({iss:service.client_email,
    scope:'https://www.googleapis.com/auth/datastore',aud:endpoint,iat:now,exp:now+3600})
  const bytes = Uint8Array.from(atob(service.private_key.replace(/-----[^-]+-----|\s/g,'')), c=>c.charCodeAt(0))
  const key = await crypto.subtle.importKey('pkcs8',bytes,{name:'RSASSA-PKCS1-v1_5',hash:'SHA-256'},false,['sign'])
  const sig = await crypto.subtle.sign('RSASSA-PKCS1-v1_5',key,enc.encode(head))
  const res = await fetch(endpoint,{method:'POST',redirect:'manual',body:new URLSearchParams({
    grant_type:'urn:ietf:params:oauth:grant-type:jwt-bearer',assertion:head+'.'+b64(new Uint8Array(sig))})})
  check(res.ok,503)
  const data = await res.json()
  check(data.access_token,503)
  cache = {token:data.access_token,until:now+Math.min(data.expires_in,3600)-90}
  return cache.token
}

export async function identity(env, token, action='lookup') {
  check(token && token.length < 8192,401)
  const response = await fetch('https://identitytoolkit.googleapis.com/v1/accounts:'+action+'?key='+encodeURIComponent(env.FIREBASE_WEB_KEY),
    {method:'POST',redirect:'manual',headers:{'Content-Type':'application/json'},body:JSON.stringify({idToken:token})})
  if (!response.ok) {
    // An ambiguous delete must leave the pending marker in place.
    if (response.status === 400 || response.status === 401) {
      const body = await response.json().catch(() => null)
      const code = body?.error?.message
      if (['INVALID_ID_TOKEN','TOKEN_EXPIRED','CREDENTIAL_TOO_OLD_LOGIN_AGAIN',
           'USER_DISABLED','INVALID_CREDENTIAL'].includes(code)) throw new Refused(401)
    }
    throw new Refused(503)
  }
  if (action === 'delete') return
  const account = (await response.json()).users?.[0]
  check(account && !account.disabled,401)
  const claims = JSON.parse(atob(token.split('.')[1].replaceAll('-','+').replaceAll('_','/')))
  check(claims.sub === account.localId && claims.aud === project &&
    claims.iss === 'https://securetoken.google.com/'+project && claims.exp > Date.now()/1000 &&
    /^[a-zA-Z0-9]{10,128}$/.test(account.localId),401)
  // Linked accounts can still present an old anonymous token.
  const anonymous=claims.firebase?.sign_in_provider==='anonymous' &&
    !account.email && !account.phoneNumber && !account.providerUserInfo?.length &&
    !account.passwordHash && !Object.keys(claims.firebase.identities ?? {}).length
  return {uid:account.localId, anonymous, recent:Math.abs(Date.now()/1000-claims.auth_time) < 300}
}

function field(value) {
  if (value == null) return {nullValue:null}
  if (typeof value === 'string') return {stringValue:value}
  if (typeof value === 'number') return {integerValue:String(value)}
  if (typeof value === 'boolean') return {booleanValue:value}
  if (Array.isArray(value)) return {arrayValue:{values:value.map(field)}}
  return {mapValue:{fields:Object.fromEntries(Object.entries(value).map(([k,v])=>[k,field(v)]))}}
}
export async function store(env) {
  return client('https://firestore.googleapis.com/v1/'+base,base,await serviceToken(env))
}
export function client(url, prefix, token) {
  async function send(path,body) {
    const res = await fetch(url+path,{method:body?'POST':'GET',redirect:'manual',
      headers:{Authorization:'Bearer '+token,'Content-Type':'application/json'},body:body?JSON.stringify(body):undefined})
    if (res.status===404 && !body) return null
    if (!res.ok) {
      const status = (await res.json().catch(()=>null))?.error?.status
      if (res.status===409 || status==='FAILED_PRECONDITION' || status==='ABORTED') throw new Refused(409)
    }
    check(res.ok,503)
    return res.json()
  }
  const get = path=>send('/'+path)
  const commit = writes=>send(':commit',{writes})
  const put = (path,data) => ({update:{name:prefix+'/'+path,fields:field(data).mapValue.fields}})
  const drop = path=>({delete:prefix+'/'+path})
  async function query(collection,where,parent='',all=false,limit=50) {
    const q={from:[{collectionId:collection,allDescendants:all}],limit}
    if(where) q.where={fieldFilter:{field:{fieldPath:where[0]},op:where[1],value:where[2]}}
    const rows = await send((parent?'/'+parent:'')+':runQuery',{structuredQuery:q})
    return rows.flatMap(row=>row.document?[row.document]:[])
  }
  async function admit(writes, members, id) {
    // Read both directions under the same transaction as the membership change.
    const documents = members.flatMap(other=>[
      prefix+'/profiles/'+id+'/blocks/'+other,
      prefix+'/profiles/'+other+'/blocks/'+id
    ])
    const {transaction}=await send(':beginTransaction',{options:{readWrite:{}}})
    check(transaction,503)
    try {
      const rows=await send(':batchGet',{documents,transaction})
      const absent=new Set(rows.map(row=>row.missing))
      check(!rows.some(row=>row.found),403)
      check(documents.every(path=>absent.has(path)),503)
      await send(':commit',{writes,transaction})
    } catch (e) {
      await send(':rollback',{transaction}).catch(()=>{})
      throw e
    }
  }

  async function room(code,id,cmd) {
    check(/^\d{6}$/.test(code) && typeof code === 'string')
    const path = 'roomSecrets/'+code, publicPath='privateRooms/'+code
    for(let i=0;i<5;i++){
      const before=await get(path)
      const state=before?JSON.parse(before.fields.state.stringValue):null
      const next=change(state,id,cmd,Date.now())
      const secret=next?put(path,{state:JSON.stringify(next),expires:next.expires,members:Object.keys(next.names)}):drop(path)
      secret.currentDocument=before?{updateTime:before.updateTime}:{exists:false}
      try {
        const writes=[secret,next?put(publicPath,view(next)):drop(publicPath)]
        if(cmd.action==='join' && !Object.hasOwn(state.names,id)){
          await admit(writes,Object.keys(state.names),id)
        } else await commit(writes)
        return
      }catch(e){if(e.status!==409 || i===4)throw e}
    }
  }
  return {get,commit,put,drop,query,room,prefix}
}
