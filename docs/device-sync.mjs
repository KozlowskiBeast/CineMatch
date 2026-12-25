import {readFileSync} from 'node:fs'
import {randomBytes} from 'node:crypto'
import {spawn,spawnSync} from 'node:child_process'
import {setTimeout as wait} from 'node:timers/promises'
import assert from 'node:assert/strict'

const [a,b]=process.argv.slice(2)
const rest=b==='rest'
const devices=rest?[a]:[a,b]
assert(a!==b && devices.every(x=>/^emulator-\d+$/.test(x)), 'Provide two different Android emulators or one emulator and rest')
const adb=process.env.ADB || 'adb'
const pkg='com.example.myapplication'
const folder='files/device-sync'
function exec(device,cmd,input) {
  const result=spawnSync(adb,['-s',device,'shell','-T',cmd],{input,encoding:'utf8',timeout:12000})
  if(result.status!==0)throw Error('ADB failed on '+device+': '+cmd)
  return result.stdout.trim()
}
const local=(d,c,input)=>exec(d,'run-as '+pkg+' '+c,input)
const signal=(d,name)=>local(d,'touch '+folder+'/'+name)
const active=d=>exec(d,'dumpsys connectivity | grep "Active default network"')
const online=d=>/network: \d+/.test(active(d))
const jobs=[]
function launch(device,role) {
  const p=spawn(adb,['-s',device,'shell','am','instrument','-w','-e','class',pkg+'.DeviceSyncTest','-e','syncRole',role,pkg+'.test/androidx.test.runner.AndroidJUnitRunner'])
  const job={device,log:'',done:false}
  job.exit=new Promise(resolve=>p.on('close',()=>{job.done=true;resolve()}))
  for(const s of [p.stdout,p.stderr])s.on('data',buf=>job.log+=buf)
  jobs.push(job)
}
async function until(label,fn,timeout=85000) {
  const end=Date.now()+timeout
  while(!await fn()){
    if(Date.now()>end || jobs.some(j=>j.done&&!j.log.includes('OK (1 test)')))throw Error('Failed: '+label)
    await wait(600)
  }
  console.log('OK',label)
}
const marker=(device,name)=>until(name,()=>local(device,'ls '+folder).split(/\s+/).includes(name))
const config=JSON.parse(readFileSync('app/google-services.json','utf8'))
assert.equal(config.project_info.project_id,'cinematch-985c3')
const api=config.client.find(c=>c.client_info.android_client_info.package_name===pkg).api_key[0].current_key
const email='sync-'+randomBytes(16).toString('hex')+'@example.invalid'
const password=randomBytes(24).toString('hex')+'Aa1!'
const post=(url,body,headers={})=>fetch(url,{method:'POST',headers:{'Content-Type':'application/json',...headers},body:JSON.stringify(body),signal:AbortSignal.timeout(20000)})
for(const d of devices){
  assert(online(d))
  local(d,'mkdir -p '+folder)
  local(d,'rm -f '+['interrupt','disconnected','queued','ready','pending','updated','offline','concurrent','verified','login'].map(f=>folder+'/'+f).join(' '))
}
assert.equal(exec(a,'cmd connectivity airplane-mode'),'disabled')
if(process.argv.includes('--interrupt')){
  const status=spawnSync(adb,['-s',a,'emu','network','status'],{encoding:'utf8'}).stdout
  assert.equal(status.match(/speed:\s+0 bits/g)?.length,2,'Use default network speed')
}
const account=await post('https://identitytoolkit.googleapis.com/v1/accounts:signUp?key='+api,{email,password,returnSecureToken:true})
if(!account.ok)throw Error('Firebase signup: '+(await account.json()).error.message)
const {localId,idToken}=await account.json()
const interrupt=process.argv.includes('--interrupt')
const movie='library/movie_7'
async function remote(path,fields){
  const mask=fields?'?'+Object.keys(fields).map(k=>'updateMask.fieldPaths='+k).join('&'):''
  const response=await fetch('https://firestore.googleapis.com/v1/projects/cinematch-985c3/databases/(default)/documents/users/'+localId+'/'+path+mask,{
    method:fields?'PATCH':'GET',headers:{Authorization:'Bearer '+idToken,'Content-Type':'application/json'},
    body:fields?JSON.stringify({fields}):undefined,signal:AbortSignal.timeout(12000)
  })
  if(response.status===404&&!fields)return null
  assert.ok(response.ok,'Firestore '+response.status)
  return (await response.json()).fields
}
let throttled=false
function speed(value) {
  const r=spawnSync(adb,['-s',a,'emu','network','speed',value],{encoding:'utf8',timeout:8000})
  assert(r.stdout?.includes('OK'))
}
let disconnected=false
function restore(){
  if(throttled){ speed('full'); throttled=false }
  if(disconnected){
    exec(a,'cmd connectivity airplane-mode disable')
    disconnected=false
  }
}
try {
  for(const d of devices)local(d,"sh -c 'cat > "+folder+"/login'",email+'\n'+password+'\n')
  if(interrupt&&!rest)signal(b,'interrupt')
  if(!rest)launch(b,'peer')
  launch(a,'writer')
  if(rest){
    await until('saved on server',async()=>!!(await remote(movie))?.savedAt)
    await remote('preferences/discovery',{name:{stringValue:'Peer'}})
  }
  await marker(a,'ready')
  if(interrupt){
    throttled=true
    speed('1')
    signal(a,'offline')
    await marker(a,'pending')
    assert(online(a))
    console.log('Pending write confirmed before disconnection')
  }
  disconnected=true
  exec(a,'cmd connectivity airplane-mode enable')
  await until('writer offline, peer online',()=>!online(a)&&(rest||online(b)),15000)
  console.log(active(a))
  if(!interrupt){
    signal(a,'offline')
    await marker(a,'pending')
  }
  signal(a,'disconnected')
  await marker(a,'queued')
  if(rest){
    const before=await remote(movie)
    if(!interrupt)assert.equal(before.reaction,undefined)
    assert.notEqual(before.reaction?.stringValue,'SUPER_LIKE')
    const result=await remote(movie,{watchedAt:{integerValue:'103'},rating:{integerValue:'8'},savedAt:{nullValue:null}})
    assert.notEqual(result.reaction?.stringValue,'SUPER_LIKE')
  }else{
    signal(b,'concurrent')
    await marker(b,'updated')
  }
  assert(!online(a))
  restore()
  await until('writer online',()=>online(a),25000)
  await marker(a,'verified')
  if(rest){
    const result=await remote(movie)
    assert.equal(result.reaction.stringValue,'SUPER_LIKE')
    assert.equal(result.rating.integerValue,'8')
    assert.equal(result.savedAt.nullValue,null)
    assert.equal((await remote('preferences/discovery')).name.stringValue,'Done')
  }else await marker(b,'verified')
  await until('instrumentation finished',()=>jobs.every(j=>j.done))
  for(const j of jobs)assert(j.log.includes('OK (1 test)'))
} finally {
  try {restore()} finally {
    for(const j of jobs)console.log(j.device,j.log.split('\n').filter(l=>/OK \(|Exception|Error|DeviceSyncTest.kt/.test(l)).slice(0,7).join('\n').replaceAll(email,'***').replaceAll(password,'***'))
    const res=await post('https://cinematch-privacy.cinematch-985c3.workers.dev/account/delete',{confirm:localId},{Authorization:'Bearer '+idToken})
    console.log('Remove test account:',res.status)
    for(const d of devices)local(d,'rm -f '+folder+'/login')
    assert.equal(res.status,200)
  }
}
