import test from 'node:test'
import assert from 'node:assert/strict'
import {change,view} from './room.mjs'
import worker from './index.mjs'
const ids=Array.from({length:11},(_,i)=>'TestPlayer'+i)
const deck=[{id:7,title:'Film',type:'MOVIE',rating:7.5}]
const create={action:'create',deck,name:'Host',majority:false}
function room(n,majority=false) {
  let r=change(null,ids[0],{...create,majority},1)
  for(const id of ids.slice(1,n))r=change(r,id,{action:'join',name:'Guest'},2)
  return change(r,ids[0],{action:'start',number:1,expires:r.expires},3)
}
const vote={action:'vote',yes:true,index:0,number:1,expires:7200001}
test('consensus for 2–10 players and both modes, no ballots in shared snapshot',()=>{
  for(let n=2;n<=10;n++)for(const majority of [true,false])for(let yes=0;yes<=n;yes++){
    let r=room(n,majority)
    for(let i=0;i<n;i++){
      assert.equal(view(r).result,null)
      assert.ok(!('ballots' in view(r)))
      r=change(r,ids[i],{...vote,yes:i<yes},5)
    }
    assert.deepEqual(r.result,yes*10>=n*(majority?7:10)?[0]:[])
    assert.deepEqual(r.ballots,{})
  }
})
test('reject stale, expired, repeated and non-member votes',()=>{
  const r=change(room(2),ids[0],vote,6)
  assert.throws(()=>change(r,ids[0],vote,7))
  assert.throws(()=>change(r,ids[2],vote,7))
  assert.throws(()=>change(r,ids[1],vote,r.expires))
  const complete=change(r,ids[1],vote,7)
  const replay={...vote,action:'replay',deck:[{...deck[0],id:33}]}
  assert.throws(()=>change(complete,ids[1],replay,8))
  const next=change(complete,ids[0],replay,9)
  assert.throws(()=>change(next,ids[0],vote,10))
  assert.equal(next.number,2)
  assert.equal(next.result,null)
})
test('limits, deck validation and leaving a round',()=>{
  assert.throws(()=>room(11))
  assert.throws(()=>change(null,ids[0],{...create,deck:deck.concat(deck)},0))
  const r=change(change(room(3),ids[0],vote,5),ids[1],vote,6)
  assert.deepEqual(change(r,ids[2],{...vote,action:'leave'},7).result,[0])
})
test('unconfigured service cannot process personal data',async()=>{
  assert.equal((await worker.fetch(new Request('https://example.test/room',{method:'POST'}),{})).status,503)
})
