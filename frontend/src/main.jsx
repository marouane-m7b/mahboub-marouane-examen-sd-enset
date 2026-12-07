import { useEffect, useState } from 'react'
import { createRoot } from 'react-dom/client'
import './style.css'

const states = { PENDING: 'En attente', EXECUTED: 'Exécuté', REJECTED: 'Rejeté', CANCELED: 'Annulé' }
const money = new Intl.NumberFormat('fr-MA', { style: 'currency', currency: 'MAD' })

async function api(path, method = 'GET', data) {
  const response = await fetch('/api/' + path, {
    method,
    ...(data && { headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(data) }),
  })
  const result = await response.json().catch(() => null)
  if (!response.ok) throw new Error(result?.error === 'Bad Request' ? 'Vérifiez les données saisies.'
    : result?.error || 'Erreur HTTP ' + response.status)
  return result
}

async function waitForProjection(resource, id, status) {
  for (let attempt = 0; attempt < 12; attempt++) {
    const response = await fetch('/api/' + resource + '/' + id)
    if (response.ok && (!status || (await response.json()).status === status)) return
    await new Promise(resolve => setTimeout(resolve, 350))
  }
  throw new Error('Commande acceptée. Actualisez la liste pour vérifier sa prise en compte.')
}

function Rib({ name = 'rib', label = 'RIB' }) {
  return <label>{label}<input name={name} required inputMode="numeric"
    maxLength={24} pattern="[0-9]{24}" placeholder="24 chiffres" /></label>
}

function Banking({ resource }) {
  const transfers = resource === 'transfers'
  const [rows, setRows] = useState(null)
  const [people, setPeople] = useState([])
  const [revision, setRevision] = useState(0)
  const [readError, setReadError] = useState('')
  const [feedback, setFeedback] = useState(null)
  const [busy, setBusy] = useState(false)
  const refresh = () => setRevision(n => n + 1)

  useEffect(() => {
    let active = true
    Promise.all([api(resource), transfers ? api('beneficiaries') : []]).then(([items, beneficiaries]) => {
      if (active) {
        setRows(items)
        setPeople(beneficiaries)
        setReadError('')
      }
    }, error => { if (active) setReadError(error.message) })
    return () => { active = false }
  }, [resource, transfers, revision])

  async function perform(action, message) {
    setBusy(true)
    setFeedback(null)
    try {
      await action()
      setFeedback({ message })
    } catch (error) {
      setFeedback({ message: error.message, failed: true })
    } finally {
      setBusy(false)
      refresh()
    }
  }

  function submit(event) {
    event.preventDefault()
    const form = event.currentTarget
    const fields = Object.fromEntries(new FormData(form))
    if (transfers) fields.amount = Number(fields.amount)
    perform(async () => {
      const { id } = await api(resource, 'POST', fields)
      form.reset()
      await waitForProjection(resource, id)
    }, 'Enregistrement créé.')
  }

  function transition(id, status) {
    perform(async () => {
      await api('transfers/' + id + '/status', 'PATCH', { status })
      await waitForProjection(resource, id, status)
    }, 'Statut mis à jour.')
  }

  const columns = transfers ? ['Bénéficiaire', 'Montant', 'Statut', 'Action'] : ['Nom', 'RIB', 'Type']
  return <section className="workspace">
    <form className="panel" onSubmit={submit}>
      <h2>{transfers ? 'Créer un virement' : 'Ajouter un bénéficiaire'}</h2>
      <fieldset disabled={busy}>
        {transfers ? <>
          <label>Bénéficiaire<select required name="beneficiaryId" defaultValue="">
            <option disabled value="">Sélectionner</option>
            {people.map(person => <option key={person.id} value={person.id}>{person.firstName} {person.lastName}</option>)}
          </select></label>
          {!people.length && <p className="muted">Ajoutez d’abord un bénéficiaire.</p>}
          <Rib name="sourceRib" label="RIB du compte débité" />
          <label>Montant (DH)<input name="amount" type="number" min="100.01" step="0.01" required /></label>
          <label>Type<select name="type"><option value="NORMAL">Normal</option><option value="INSTANTANE">Instantané</option></select></label>
          <label>Description<input name="description" maxLength={255} /></label>
        </> : <>
          <label>Nom<input name="lastName" maxLength={255} required /></label>
          <label>Prénom<input name="firstName" maxLength={255} required /></label>
          <Rib />
          <label>Type<select name="type"><option value="PHYSIQUE">Personne physique</option><option value="MORALE">Personne morale</option></select></label>
        </>}
        <button className="primary">{busy ? 'Traitement…' : 'Enregistrer'}</button>
      </fieldset>
      {feedback && <p role={feedback.failed ? 'alert' : 'status'} className={feedback.failed ? 'error' : 'success'}>{feedback.message}</p>}
    </form>
    <div className="panel">
      <div className="heading"><h2>{transfers ? 'Virements' : 'Bénéficiaires'} {rows && <small>{rows.length}</small>}</h2>
        <button onClick={refresh}>Actualiser</button></div>
      {readError ? <p className="error" role="alert">{readError}</p> : rows === null ? <p>Chargement…</p>
        : !rows.length ? <p className="muted">Aucun enregistrement.</p> : <div className="scroll"><table>
          <thead><tr>{columns.map(column => <th key={column} scope="col">{column}</th>)}</tr></thead>
          <tbody>{rows.map(row => {
            const person = people.find(item => item.id === row.beneficiaryId)
            return <tr key={row.id}>{transfers ? <>
              <td>{person ? person.firstName + ' ' + person.lastName : row.beneficiaryId}<small>{row.description}</small></td>
              <td className="nowrap">{money.format(row.amount)}</td>
              <td><span className={'state ' + row.status}>{states[row.status]}</span></td>
              <td>{row.status === 'PENDING' && <select aria-label={'Statut du virement ' + row.id} disabled={busy}
                value="" onChange={event => transition(row.id, event.target.value)}>
                <option disabled value="">Changer…</option><option value="EXECUTED">Exécuter</option>
                <option value="REJECTED">Rejeter</option><option value="CANCELED">Annuler</option>
              </select>}</td>
            </> : <><td>{row.firstName} {row.lastName}</td><td className="nowrap">{row.rib}</td>
              <td>{row.type === 'PHYSIQUE' ? 'Personne physique' : 'Personne morale'}</td></>}</tr>
          })}</tbody>
        </table></div>}
    </div>
  </section>
}

function Assistant() {
  const [messages, setMessages] = useState([])
  const [busy, setBusy] = useState(false)
  async function send(event) {
    event.preventDefault()
    const form = event.currentTarget
    const message = new FormData(form).get('message').trim()
    if (!message) return
    form.reset()
    setMessages(items => [...items, { author: 'Vous', text: message }])
    setBusy(true)
    try {
      const { answer } = await api('chat', 'POST', { message })
      setMessages(items => [...items, { author: 'Assistant', text: answer }])
    } catch (error) {
      setMessages(items => [...items, { author: 'Assistant', text: error.message, failed: true }])
    } finally {
      setBusy(false)
    }
  }
  return <section className="panel assistant">
    <h2>Assistant bancaire</h2>
    <div className="messages" role="log">
      {!messages.length && <p className="muted">Posez une question sur vos bénéficiaires ou vos virements.</p>}
      {messages.map(({ author, text, failed }, index) => <article key={index} className={failed ? 'error' : ''}>
        <strong>{author}</strong><p>{text}</p>
      </article>)}
      {busy && <p>Consultation en cours…</p>}
    </div>
    <form onSubmit={send}><label htmlFor="message">Votre message</label>
      <div className="heading"><input id="message" name="message" required maxLength={1000} placeholder="Combien de virements ?" />
        <button disabled={busy} className="primary">Envoyer</button></div>
    </form>
  </section>
}

function App() {
  const [tab, setTab] = useState('beneficiaries')
  const labels = { beneficiaries: 'Bénéficiaires', transfers: 'Virements', chat: 'Assistant' }
  return <>
    <header><div className="container"><h1>Espace bancaire</h1>
      <nav aria-label="Sections">{Object.entries(labels).map(([key, label]) =>
        <button key={key} aria-pressed={tab === key} onClick={() => setTab(key)}>{label}</button>)}</nav>
    </div></header>
    <main className="container">{tab === 'chat' ? <Assistant /> : <Banking key={tab} resource={tab} />}</main>
  </>
}

createRoot(document.getElementById('root')).render(<App />)
