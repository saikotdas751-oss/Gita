import { FormEvent, useEffect, useState } from 'react'
import { createRoot } from 'react-dom/client'
import { initializeApp } from 'firebase/app'
import { getAuth, onAuthStateChanged, signInWithEmailAndPassword, signOut, User } from 'firebase/auth'
import { getFirestore, collection, doc, getDocs, addDoc, setDoc, deleteDoc } from 'firebase/firestore'

const env = (import.meta as any).env
const app = initializeApp({ apiKey: env.VITE_API_KEY, authDomain: env.VITE_AUTH_DOMAIN, projectId: env.VITE_PROJECT_ID, appId: env.VITE_APP_ID })
const auth = getAuth(app), db = getFirestore(app)
const fields = {
  mantras: ['title', 'deity', 'category', 'sanskrit', 'pronunciation', 'meaning', 'source'],
  quotes: ['title', 'text', 'category', 'attribution', 'source'],
}
type Kind = keyof typeof fields

function Manager({ kind }: { kind: Kind }) {
  const [list, setList] = useState<any[]>([])
  const [form, setForm] = useState<any>({})
  const [message, setMessage] = useState('')
  const load = async () => setList((await getDocs(collection(db, kind))).docs.map(d => ({ id: d.id, ...d.data() })))
  const run = async (task: () => Promise<unknown>, done: string) => {
    try { await task(); await load(); setMessage(done) } catch (e) { setMessage(String(e)) }
  }
  useEffect(() => { run(async () => {}, '') }, [])
  const save = (e: FormEvent) => {
    e.preventDefault()
    const { id, ...data } = form
    data.published = !!data.published
    run(async () => { id ? await setDoc(doc(db, kind, id), data) : await addDoc(collection(db, kind), data); setForm({}) }, 'Saved')
  }
  return <>
    <form onSubmit={save}>
      {fields[kind].map(f => <label key={f}>{f}
        <textarea rows={f === 'title' ? 1 : 3} required={f === 'title' || f === 'source'} value={form[f] ?? ''} onChange={e => setForm({ ...form, [f]: e.target.value })} />
      </label>)}
      <label><input type="checkbox" checked={!!form.published} onChange={e => setForm({ ...form, published: e.target.checked })} /> Published</label><br />
      <button>Save</button> <button type="button" onClick={() => setForm({})}>Clear</button>
    </form>
    <p>{message}</p>
    {list.map(x => <p key={x.id}>{x.title} ({x.published ? 'published' : 'draft'}){' '}
      <button onClick={() => setForm(x)}>Edit</button>{' '}
      <button onClick={() => { if (confirm(`Delete ${x.title}?`)) run(() => deleteDoc(doc(db, kind, x.id)), 'Deleted') }}>Delete</button></p>)}
  </>
}

function App() {
  const [user, setUser] = useState<User | null>(null)
  const [kind, setKind] = useState<Kind>('mantras')
  const [error, setError] = useState('')
  useEffect(() => onAuthStateChanged(auth, setUser), [])
  if (!user) return <form onSubmit={e => {
    e.preventDefault()
    const f = new FormData(e.currentTarget)
    signInWithEmailAndPassword(auth, String(f.get('email')), String(f.get('password'))).catch(() => setError('Sign-in failed. Check email and password.'))
  }}><h1>Gita Admin</h1><input name="email" type="email" placeholder="Email" required /><input name="password" type="password" placeholder="Password" required /><button>Sign in</button><p>{error}</p></form>
  return <>
    <button onClick={() => signOut(auth)}>Sign out</button>
    {user.uid !== env.VITE_ADMIN_UID ? <p>This account does not have admin access.</p> : <>
      <select value={kind} onChange={e => setKind(e.target.value as Kind)}><option value="mantras">Mantras</option><option value="quotes">Quotes</option></select>
      <Manager key={kind} kind={kind} />
    </>}
  </>
}
createRoot(document.getElementById('root')!).render(<App />)
