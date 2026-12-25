import {pathToFileURL} from 'node:url'

// Only an operator with independent Auth read access can confirm absence.
export async function recover(auth, db, uid, apply = false) {
  if (!/^[a-zA-Z0-9]{10,128}$/.test(uid ?? '')) throw Error('Invalid UID')
  const ref = db.doc('deletions/' + uid)
  const snapshot = await ref.get()
  const job = snapshot.data()
  if (job?.pending !== true || 'expires' in job || !snapshot.updateTime ||
      !Number.isSafeInteger(job.requestedAt) || job.requestedAt <= 0 ||
      Date.now() - job.requestedAt < 120000) return 'not-eligible'
  try {
    await auth.getUser(uid)
    return 'account-exists'
  } catch (error) {
    if (error.code !== 'auth/user-not-found') throw error
  }
  if (!apply) return 'ready'
  return db.runTransaction(async tx => {
    const current = await tx.get(ref)
    if (!current.updateTime?.isEqual(snapshot.updateTime)) return 'changed'
    tx.set(ref, {expires:Date.now() + 7200000})
    return 'scheduled'
  })
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
  if (process.env.FIREBASE_AUTH_EMULATOR_HOST || process.env.FIRESTORE_EMULATOR_HOST)
    throw Error('Refusing mixed emulator and production environments')
  const {initializeApp, applicationDefault} = await import('firebase-admin/app')
  const {getAuth} = await import('firebase-admin/auth')
  const {getFirestore} = await import('firebase-admin/firestore')
  const app = initializeApp({projectId:'cinematch-985c3',credential:applicationDefault()})
  console.log(await recover(getAuth(app), getFirestore(app), process.argv[2], process.argv[3] === '--apply'))
}
