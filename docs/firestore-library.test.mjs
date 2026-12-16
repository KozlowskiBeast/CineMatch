// Only the local Firestore emulator and a synthetic demo project.
import { test } from 'node:test'
import assert from 'node:assert/strict'
import { randomUUID } from 'node:crypto'
const project = 'demo-cinematch'
const owner = randomUUID().replaceAll('-', '')
const root = 'http://127.0.0.1:18281/v1/projects/' + project + '/databases/(default)/documents/users/' + owner + '/'
const tokenPart = obj => Buffer.from(JSON.stringify(obj)).toString('base64url')
function identity(uid, provider = 'password') {
  const iat = Math.floor(Date.now()/1000)
  return tokenPart({alg:'none',typ:'JWT'}) + '.' + tokenPart({
    sub:uid,user_id:uid,iat,exp:iat+3600,auth_time:iat,aud:project,
    iss:'https://securetoken.google.com/'+project,firebase:{sign_in_provider:provider}
  }) + '.'
}
const user = identity(owner)
async function request(path, auth, fields, expected) {
  const res = await fetch(root + path,{
    method: fields ? 'PATCH' : 'GET',
    headers: {'Content-Type':'application/json',...(auth ? {Authorization:'Bearer '+auth} : {})},
    body: fields ? JSON.stringify({fields}) : undefined
  })
  const data = await res.json()
  assert.equal(res.status,expected,JSON.stringify(data.error))
  return data
}
const str = stringValue => ({stringValue})
const num = integerValue => ({integerValue:String(integerValue)})
const film = {id:num(7),title:str('Test'),type:str('movie'),reaction:str('LIKE'),reactedAt:num(100),savedAt:num(50)}
for (const [path, data] of Object.entries({
  'library/movie_7':film,
  'preferences/discovery':{name:str('Test'),genres:{mapValue:{fields:{'1':str('Test')}}}},
  ['matchHistory/'+randomUUID()]:{time:num(100),record:str('{}')}
})) {
  test('private '+path.split('/')[0],async()=>{
    await request(path,user,data,200)
    await request(path,user,null,200)
    for (const auth of [null,identity('anotherAccount'),identity(owner,'anonymous')]) {
      await request(path,auth,null,403)
      await request(path,auth,data,403)
    }
  })
}
test('validate title, rating, identity, reaction and fields',async()=>{
  for (const patch of [{rating:num(11),watchedAt:num(50)},{type:str('tv')},{title:str('')},{reaction:str('wrong')},{extra:num(1)}])
    await request('library/movie_7',user,{...film,...patch},403)
  await request('library/movie_7',user,{...film,rating:num(9),watchedAt:num(50),savedAt:{nullValue:null}},200)
  await request('library/movie_7',user,{...film,reaction:{nullValue:null},reactedAt:{nullValue:null}},200)
  await request('library',user,null,200)
  await request('library',identity('anotherAccount'),null,403)
})
test('two sessions on the same account preserve unrelated fields',async()=>{
  const path = 'library/movie_25'
  const otherSession = identity(owner,'google.com')
  await request(path,user,{...film,id:num(25)},200)
  await request(path+'?updateMask.fieldPaths=watchedAt&updateMask.fieldPaths=savedAt',otherSession,
    {watchedAt:num(75),savedAt:{nullValue:null}},200)
  await request(path+'?updateMask.fieldPaths=rating',user,{rating:num(8)},200)
  const {fields} = await request(path,otherSession,null,200)
  assert.equal(fields.rating.integerValue,'8')
  assert.equal(fields.reaction.stringValue,'LIKE')
  assert.equal(fields.savedAt.nullValue,null)
  assert.equal(fields.watchedAt.integerValue,'75')
  await request(path+'?updateMask.fieldPaths=rating',identity('otherAccount'),{rating:num(9)},403)
})
