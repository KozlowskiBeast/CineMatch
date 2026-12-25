import {test} from 'node:test'
import assert from 'node:assert/strict'
import {recover} from './recover-deletion.mjs'

test('recovery requires confirmed absence and the same pending version', async () => {
  const uid = 'TestUser123456'
  const job = {pending:true,requestedAt:Date.now()-180000}
  const version = {isEqual:other=>other===version}
  let written, current = version
  const ref = {get:async()=>({data:()=>job,updateTime:version})}
  const db = {doc:path=>{assert.equal(path,'deletions/'+uid);return ref},
    runTransaction:fn=>fn({get:async()=>({updateTime:current}),set:(target,data)=>{
      assert.equal(target,ref)
      written=data
    }})}
  const missing = {getUser:async()=>{throw {code:'auth/user-not-found'}}}
  await assert.rejects(recover({getUser:async()=>{throw Error('offline')}},db,uid,true))
  assert.equal(await recover({getUser:async()=>({uid})},db,uid,true),'account-exists')
  assert.equal(await recover(missing,db,uid),'ready')
  current=null
  assert.equal(await recover(missing,db,uid,true),'changed')
  current=version
  job.pending=false
  assert.equal(await recover(missing,db,uid,true),'not-eligible')
  job.pending=true
  assert.equal(written,undefined)
  assert.equal(await recover(missing,db,uid,true),'scheduled')
  assert.ok(written.expires>Date.now()+7100000)
})
