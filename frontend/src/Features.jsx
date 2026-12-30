import { useEffect, useRef, useState } from 'react';
import { api } from './api';

export function Dialog({ title, close, children, busy }) {
  const ref = useRef(null);
  useEffect(() => {
    const dialog = ref.current;
    dialog.showModal();
    return () => dialog.close();
  }, []);
  return (
    <dialog ref={ref} aria-labelledby="dialog-title" onCancel={event => {
      event.preventDefault();
      if (!busy) close();
    }}>
      <div className="card-heading">
        <h2 id="dialog-title">{title}</h2>
        <button className="inline-link" disabled={busy} onClick={close}>Close</button>
      </div>
      {children}
    </dialog>
  );
}

export function Tabs({ options, value, change }) {
  return <div className="choices">
    {options.map(option => (
      <button key={option} aria-pressed={value === option} onClick={() => change(option)}>
        {option}
      </button>
    ))}
  </div>;
}

export function Filters({ items, filters, update, clear }) {
  return <div className="filters">
    {['category', 'colour', 'location'].map(field => (
      <label key={field}>{field}
        <select value={filters[field] || ''} onChange={e => update({...filters, [field]: e.target.value})}>
          <option value="">Any</option>
          {[...new Set(items.map(item => item[field]).filter(Boolean))].sort().map(value =>
            <option key={value}>{value}</option>
          )}
        </select>
      </label>
    ))}
    <button className="button-secondary" onClick={clear}>Clear filters</button>
  </div>;
}

export function Photo({ photo, change }) {
  const input = useRef(null);
  const preview = useRef(null);
  useEffect(() => {
    if (!photo?.file) return;
    const url = URL.createObjectURL(photo.file);
    preview.current.src = url;
    return () => URL.revokeObjectURL(url);
  }, [photo]);
  return <div className="full-field">
    <label htmlFor="photo">Item photo (optional)</label>
    <input id="photo" ref={input} type="file" accept="image/jpeg,image/png,image/webp"
      onChange={e => {
        const file = e.target.files[0];
        if (!file) return;
        if (!['image/jpeg','image/png','image/webp'].includes(file.type)) {
          e.target.value = '';
          window.alert('Choose a JPEG, PNG or WebP image.');
          return;
        }
        change({ file });
      }}/>
    {(photo?.file || photo?.imageUrl) && <>
      <img key={photo.file ? 'local' : 'remote'} className="preview" ref={preview}
        src={photo.imageUrl || undefined} alt="Report preview"/>
      <button type="button" className="delete-link" onClick={() => {
        input.current.value = '';
        change(null);
      }}>Remove photo</button>
    </>}
  </div>;
}

export function MatchActions({ match, items, submitted, eligible, done }) {
  const [mode, setMode] = useState('');
  const [proof, setProof] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const active = submitted?.find(c => c.matchId === match.id && ['PENDING','ACCEPTED'].includes(c.status));
  const canClaim = eligible && submitted && !active && match.status === 'PENDING'
    && items[1]?.status === 'AVAILABLE';
  async function claim(event) {
    event.preventDefault();
    setBusy(true);
    setError('');
    try {
      await api('/claims', { method: 'POST', body: JSON.stringify({
        matchId: match.id, claimMessage: proof.trim()
      }) });
      setMode('');
      done();
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }
  return <>
    <div className="actions">
      <button className="button-secondary" onClick={() => setMode('details')}>Compare items</button>
      {active && <span className="status-pill">Claim {active.status}</span>}
      {canClaim && <button className="button-primary" onClick={() => setMode('claim')}>Claim item</button>}
    </div>
    {mode && <Dialog title={mode === 'claim' ? 'Claim item' : 'Match details'}
      busy={busy} close={() => { setMode(''); setError(''); }}>
      <strong>{match.status === 'REJECTED' ? 'Inactive match' : 'Match'} #{match.id} · {match.similarityScore}% similarity</strong>
      {items.map((item,i) => <section className="comparison" key={i}>
        <h3>{i ? 'Found' : 'Lost'} · {item?.itemName || (i ? match.foundItemName : match.lostItemName)}</h3>
        {item?.imageUrl && <img className="preview" src={item.imageUrl} alt={item.itemName}/>}
        <p>{item ? [item.dateLost || item.dateFound, item.location, item.category, item.colour, item.brand, item.status].filter(Boolean).join(' · ') : 'Report unavailable'}</p>
        <p>{item?.description}</p>
      </section>)}
      {mode === 'claim' && <form onSubmit={claim}>
        <label htmlFor="proof">How can the finder verify ownership?</label>
        <textarea id="proof" required value={proof} onChange={e => setProof(e.target.value)}
          placeholder="Describe a hidden mark or unique detail. Leave out contact details and passwords."/>
        {error && <p role="alert">{error}</p>}
        <button disabled={busy || !proof.trim() || !canClaim} className="button-primary">Submit claim</button>
      </form>}
    </Dialog>}
  </>;
}

export function Claims({ lists, refresh, notify, tab, setTab }) {
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [contact, setContact] = useState(null);
  const received = tab === 'Received';
  const claims = received ? lists.received : lists.submitted;

  async function act(id, action) {
    const read = action === 'contact';
    const prompt = action === 'return'
      ? 'Confirm that you physically returned this item to the claimant?'
      : 'Do you want to ' + action + ' claim #' + id + '?';
    if (!read && !window.confirm(prompt)) return;
    setBusy(true);
    setError('');
    try {
      const result = await api('/claims/' + id + '/' + action, {
        method: read ? 'GET' : 'PUT', cache: 'no-store'
      });
      if (read) setContact(result);
      else {
        notify({ approve: 'Claim approved.', reject: 'Claim rejected.', return: 'Handover confirmed.' }[action]);
        refresh();
      }
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }
  return <>
    <div className="page-heading">
      <h1>My claims</h1>
      <button className="button-secondary" onClick={() => { setError(""); refresh(); }}>Refresh</button>
    </div>
    <Tabs options={['Submitted','Received']} value={tab} change={next => { setError(''); setTab(next); }}/>
    {error && <div role="alert" className="alert error-alert">{error}</div>}
    {claims?.length === 0 && <div className="empty-state">No {tab.toLowerCase()} claims yet.</div>}
    <div className="notification-feed">
      {claims?.map(c => {
        const match = lists.matches?.find(m => m.id === c.matchId);
        return <article key={c.id} className="content-card">
          <div className="card-heading">
            <h3>Claim #{c.id} · {match?.foundItemName || 'Match #' + c.matchId}</h3>
            <span className="status-pill">{c.status}</span>
          </div>
          <small>Match #{c.matchId} · {new Date(c.createdAt).toLocaleString()}</small>
          {received && <p>From <strong>{c.claimantName}</strong></p>}
          <p className="proof">{c.claimMessage}</p>
          {received && c.status === 'PENDING' && <div className="actions">
            {match?.status === 'REJECTED'
              ? <p>This match is inactive. Approval is unavailable.</p>
              : <button disabled={busy} className="button-primary" onClick={() => act(c.id,'approve')}>Approve</button>}
            <button disabled={busy} className="button-secondary" onClick={() => act(c.id,'reject')}>Reject</button>
          </div>}
          {c.status === 'ACCEPTED' && <p>
            {c.itemStatus === 'RETURNED' ? 'Handover confirmed' : 'Awaiting handover'}
          </p>}
          {received && c.status === 'ACCEPTED' && c.itemStatus !== 'RETURNED' &&
            <button disabled={busy} className="button-primary" onClick={() => act(c.id,'return')}>Mark as returned</button>}
          {!received && c.status === 'ACCEPTED' &&
            <button disabled={busy} className="button-secondary" onClick={() => act(c.id,'contact')}>View finder contact</button>}
        </article>;
      })}
    </div>
    {contact && <Dialog title="Finder contact" close={() => setContact(null)}>
      <strong>{contact.finderName}</strong>
      {contact.email && <p>Email · {contact.email}</p>}
      {contact.phone && <p>Phone · {contact.phone}</p>}
      <p>Only contact methods enabled by both users appear here. Manage yours in Profile.</p>
    </Dialog>}
  </>;
}

export function Profile({ user, logout, notify }) {
  const [prefs, setPrefs] = useState(null);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const [retry, setRetry] = useState(0);
  useEffect(() => {
    const controller = new AbortController();
    api('/users/contact-preferences', { signal: controller.signal, cache: 'no-store' })
      .then(setPrefs).catch(err => {
        if (!controller.signal.aborted) setError(err.message);
      });
    return () => controller.abort();
  }, [retry]);
  async function save(event) {
    event.preventDefault();
    setError('');
    setBusy(true);
    try {
      const { shareEmail, sharePhone } = prefs;
      await api('/users/contact-preferences', {
        method: 'PUT', body: JSON.stringify({shareEmail, sharePhone})
      });
      notify('Contact preferences saved.');
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }
  return <section className="content-card">
    <div className="page-heading">
      <h1>Profile</h1>
      <button className="button-secondary" onClick={logout}>Log out</button>
    </div>
    <h2>{user.fullName}</h2>
    <p>{user.email} · {user.role}</p>
    {prefs?.phone && <p>{prefs.phone}</p>}
    <h3 className="comparison">Contact sharing</h3>
    <p>After approval, the claimant can see the finder’s details only for methods both people enable.</p>
    {error && <p role="alert">{error}</p>}
    {!prefs && (error ? <button onClick={() => { setError(''); setRetry(retry + 1); }}>Retry</button> : <p>Loading preferences…</p>)}
    {prefs && <form onSubmit={save}>
      <fieldset disabled={busy}>
        {['shareEmail','sharePhone'].map(key => <label key={key}>
          <input type="checkbox" checked={prefs[key]} onChange={e => setPrefs({...prefs,[key]:e.target.checked})}/>
          {key === 'shareEmail' ? ' Email' : ' Phone'}
        </label>)}
        <button className="button-primary">Save preferences</button>
      </fieldset>
    </form>}
  </section>;
}
