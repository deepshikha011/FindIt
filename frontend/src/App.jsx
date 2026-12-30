
import { useCallback, useEffect, useMemo, useState } from 'react';

import { api, unwrap } from './api';
import { Dialog, Filters, Tabs, MatchActions, Photo, Profile, Claims } from './Features';

const NAV = [
  { id: 'overview', label: 'Overview', icon: 'grid' },
  { id: 'report', label: 'Report an item', icon: 'plus' },
  { id: 'lost', label: 'Lost items', icon: 'search' },
  { id: 'found', label: 'Found items', icon: 'check' },
  { id: 'reports', label: 'My reports', icon: 'file' },
  { id: 'matches', label: 'My matches', icon: 'match' },
  { id: 'notifications', label: 'Notifications', icon: 'bell' },
  { id: 'claims', label: 'My claims', icon: 'claim' },
  { id: 'profile', label: 'Profile', icon: 'person' }
];

function getStoredUser() {
  try {
    return JSON.parse(sessionStorage.getItem('finditUser') || 'null');
  } catch {
    return null;
  }
}

function Icon({ name, size = 19 }) {
  const common = {
    width: size,
    height: size,
    viewBox: '0 0 24 24',
    fill: 'none',
    stroke: 'currentColor',
    strokeWidth: 1.8,
    strokeLinecap: 'round',
    strokeLinejoin: 'round',
    'aria-hidden': true
  };

  const paths = {
    claim: <path d="M12 3 4 6v6q0 5 8 9 8-4 8-9V6Z M8 12l3 3 5-6"/>,
    person: <><circle cx="12" cy="8" r="4"/><path d="M4 21a8 8 0 0 1 16 0"/></>,
    grid: <>
      <rect x="3.5" y="3.5" width="7" height="7" rx="1.5"/>
      <rect x="13.5" y="3.5" width="7" height="7" rx="1.5"/>
      <rect x="3.5" y="13.5" width="7" height="7" rx="1.5"/>
      <rect x="13.5" y="13.5" width="7" height="7" rx="1.5"/>
    </>,
    plus: <path d="M12 5v14M5 12h14"/>,
    search: <>
      <circle cx="10.8" cy="10.8" r="6.8"/>
      <path d="m16 16 4.5 4.5"/>
    </>,
    check: <path d="m5 12 4.2 4.2L19.5 6"/>,
    file: <>
      <path d="M7 3.5h7l4 4v13H7z"/>
      <path d="M14 3.5v4h4M10 12h5M10 16h5"/>
    </>,
    match: <>
      <path d="M8 8h8M8 16h8"/>
      <path d="m5 5-3 3 3 3M19 13l3 3-3 3"/>
    </>,
    bell: <>
      <path d="M18 9a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9"/>
      <path d="M10 21h4"/>
    </>,
    logout: <>
      <path d="M10 17l5-5-5-5M15 12H3"/>
      <path d="M12 3h6a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2h-6"/>
    </>,
    arrow: <path d="M5 12h14M13 6l6 6-6 6"/>,
    refresh: <>
      <path d="M20 7v5h-5"/>
      <path d="M4.8 9a7.5 7.5 0 0 1 12.7-3L20 8M4 17v-5h5"/>
      <path d="M19.2 15a7.5 7.5 0 0 1-12.7 3L4 16"/>
    </>,
    pin: <>
      <path d="M20 10c0 5-8 11-8 11S4 15 4 10a8 8 0 1 1 16 0Z"/>
      <circle cx="12" cy="10" r="2.5"/>
    </>,
    calendar: <>
      <rect x="3" y="5" width="18" height="16" rx="2"/>
      <path d="M16 3v4M8 3v4M3 10h18"/>
    </>,
    image: <>
      <rect x="3" y="4" width="18" height="16" rx="2"/>
      <circle cx="8.5" cy="9" r="1.5"/>
      <path d="m21 15-5-5L5 20"/>
    </>,
    close: <path d="m6 6 12 12M18 6 6 18"/>,
    menu: <path d="M4 6h16M4 12h16M4 18h16"/>,
    spark: <>
      <path d="m12 3 1.8 5.2L19 10l-5.2 1.8L12 17l-1.8-5.2L5 10l5.2-1.8L12 3Z"/>
      <path d="m19 16 .8 2.2L22 19l-2.2.8L19 22l-.8-2.2L16 19l2.2-.8L19 16Z"/>
    </>
  };

  return <svg {...common}>{paths[name] || paths.grid}</svg>;
}

function PageTitle({ eyebrow, title, description, action }) {
  return (
    <div className="page-heading">
      <div>
        {eyebrow && <div className="eyebrow">{eyebrow}</div>}
        <h1>{title}</h1>
        {description && <p>{description}</p>}
      </div>
      {action && <div className="heading-action">{action}</div>}
    </div>
  );
}

function StatCard({ label, value, icon, tone, footnote }) {
  return (
    <article className="stat-card">
      <div className={`stat-icon ${tone}`}>
        <Icon name={icon} size={20}/>
      </div>
      <div className="stat-copy">
        <span>{label}</span>
        <strong>{value}</strong>
        {footnote && <small>{footnote}</small>}
      </div>
    </article>
  );
}

function EmptyState({ icon = 'search', title, text, action }) {
  return (
    <div className="empty-state">
      <div className="empty-icon">
        <Icon name={icon} size={25}/>
      </div>
      <h3>{title}</h3>
      <p>{text}</p>
      {action}
    </div>
  );
}

function ItemCard({ item, type, onDelete, deleting, onEdit, detail = false }) {
  const [open, setOpen] = useState(false);
  const date = type === 'lost' ? item.dateLost : item.dateFound;

  return (
    <article className="item-card">
      <div className="item-photo">
        {item.imageUrl ? (
          <img src={item.imageUrl} alt={item.itemName || 'Reported item'}/>
        ) : (
          <div className={`photo-placeholder ${type}`}>
            <Icon name="image" size={27}/>
            <span>No image added</span>
          </div>
        )}
        <span className={`item-kind ${type}`}>
          {type === 'lost' ? 'Lost item' : 'Found item'}
        </span>
      </div>

      <div className="item-info">
        <div className="item-title-line">
          <h3>{item.itemName || 'Unnamed item'}</h3>
          {item.status && <span className="status-pill">{item.status}</span>}
        </div>

        <p className="item-description">
          {item.description || 'No additional description provided.'}
        </p>

        <div className="item-details">
          <span><Icon name="pin" size={14}/>{item.location || 'Location not provided'}</span>
          <span><Icon name="calendar" size={14}/>{date || 'Date not provided'}</span>
        </div>

        <div className="item-tags">
          {item.category && <span>{item.category}</span>}
          {item.colour && <span>{item.colour}</span>}
          {item.brand && <span>{item.brand}</span>}
        </div>

        {!detail && <div className="actions">
          <button className="inline-link" onClick={() => setOpen(true)}>View details</button>
          {onEdit && <button className="button-secondary" onClick={onEdit}>Edit report</button>}
        </div>}
        {open && <Dialog title="Report details" close={() => setOpen(false)}>
          <ItemCard item={item} type={type} detail/>
        </Dialog>}
        {onDelete && (
          <button className="delete-link" disabled={deleting} onClick={onDelete}>
            Delete report
          </button>
        )}
      </div>
    </article>
  );
}

function AuthScreen({ onLogin, onRegister, expired }) {
  const [visible, setVisible] = useState(false);
  const [mode, setMode] = useState('login');
  const [form, setForm] = useState({
    fullName: '',
    email: '',
    password: '',
    phone: ''
  });
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(expired ? 'Your session has expired. Please sign in again.' : '');
  const [success, setSuccess] = useState('');

  async function submit(event) {
    event.preventDefault();
    setBusy(true);
    setError('');
    setSuccess('');

    try {
      if (mode === 'register') {
        await onRegister(form);
        setMode('login');
        setForm(current => ({ ...current, password: '' }));
        setSuccess('Your account has been created. Sign in to continue.');
      } else {
        await onLogin({
          email: form.email,
          password: form.password
        });
      }
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <main className="auth-layout">
      <section className="auth-visual">
        <div className="auth-brand">
          <span className="brand-mark">F</span>
          <span>findit</span>
        </div>

        <div className="auth-visual-content">
          <div className="auth-kicker">
            <Icon name="spark" size={15}/>
            YOUR COMMUNITY, CONNECTED
          </div>

          <h1>
            Lost things<br/>
            find their way<br/>
            <em>back home.</em>
          </h1>

          <p>
            A smarter way to report, discover and reunite lost belongings
            with the people who matter.
          </p>

          <div className="auth-steps">
            <div><b>01</b><span>Report an item</span></div>
            <div><b>02</b><span>Discover a match</span></div>
            <div><b>03</b><span>Reconnect</span></div>
          </div>
        </div>

        <div className="auth-visual-footer">
          Making small reunions happen, every day.
        </div>

        <div className="visual-orb orb-one"/>
        <div className="visual-orb orb-two"/>
      </section>

      <section className="auth-panel">
        <form className="auth-form" onSubmit={submit}>
          <div className="auth-mobile-brand">
            <span className="brand-mark">F</span> findit
          </div>

          <div className="auth-kicker light-kicker">
            {mode === 'login' ? 'WELCOME BACK' : 'GET STARTED'}
          </div>

          <h2>
            {mode === 'login' ? 'Sign in to your space' : 'Create your account'}
          </h2>

          <p className="auth-subtitle">
            {mode === 'login'
              ? 'Pick up where you left off.'
              : 'Join your community and help bring items home.'}
          </p>

          {error && <div className="alert error-alert">{error}</div>}
          {success && <div className="alert success-alert">{success}</div>}

          {mode === 'register' && (
            <>
              <label htmlFor="fullName">Full name</label>
              <input
                id="fullName"
                value={form.fullName}
                onChange={e => setForm({...form, fullName:e.target.value})}
                placeholder="Your full name"
                required
              />
            </>
          )}

          <label htmlFor="email">Email address</label>
          <input
            id="email"
            type="email"
            value={form.email}
            onChange={e => setForm({...form, email:e.target.value})}
            placeholder="you@example.com"
            required
          />

          <div className="password-line">
            <label htmlFor="password">Password</label>
            <button type="button" className="inline-link" onClick={() => setVisible(!visible)}>
              {visible ? 'Hide password' : 'Show password'}
            </button>
          </div>
          <input
            id="password"
            type={visible ? "text" : "password"}
            minLength={mode === 'register' ? 8 : undefined}
            value={form.password}
            onChange={e => setForm({...form, password:e.target.value})}
            placeholder="Enter your password"
            required
          />

          {mode === 'register' && (
            <>
              <label htmlFor="phone">
                Phone number <span className="optional-label">Optional</span>
              </label>
              <input
                id="phone"
                value={form.phone}
                onChange={e => setForm({...form, phone:e.target.value})}
                placeholder="Your phone number"
              />
            </>
          )}

          <button className="button-primary auth-submit" disabled={busy}>
            {busy ? 'Please wait…' :
              mode === 'login' ? 'Sign in' : 'Create account'}
            <Icon name="arrow" size={17}/>
          </button>

          <div className="auth-switch">
            {mode === 'login' ? "New to FindIt?" : 'Already have an account?'}
            <button
              type="button"
              onClick={() => {
                setMode(mode === 'login' ? 'register' : 'login');
                setError('');
                setSuccess('');
              }}
            >
              {mode === 'login' ? 'Create an account' : 'Sign in'}
            </button>
          </div>

          <div className="auth-privacy">
            Your community lost & found workspace
          </div>
        </form>
      </section>
    </main>
  );
}

function emptyReport() {
  return {
      itemName: '',
      description: '',
      category: '',
      colour: '',
      brand: '',
      location: '',
      date: new Date().toLocaleDateString('sv-SE')
    };
}

const EMPTY_LIST = [];
const endpoints = {
  lostItems: '/items/lost',
  foundItems: '/items/found',
  myLost: '/items/lost/my-items',
  myFound: '/items/found/my-items',
  matches: '/matches/my-matches',
  notifications: '/notifications',
  submitted: '/claims/submitted',
  received: '/claims/received'
};

const pageLists = {
  overview: ['lostItems','foundItems','myLost','myFound','matches','notifications'],
  lost: ['lostItems'],
  found: ['foundItems'],
  reports: ['myLost','myFound','matches'],
  matches: ['matches','submitted','myLost','lostItems','foundItems'],
  claims: ['submitted','received','matches','foundItems'],
  profile: [],
  notifications: ['notifications'],
  report: []
};

export default function App() {
  const [user, setUser] = useState(() => sessionStorage.getItem('finditToken') ? getStoredUser() : null);
  const [expired, setExpired] = useState(false);
  const [page, setPage] = useState('overview');
  const [mobileNav, setMobileNav] = useState(false);

  const [lists, setLists] = useState({});
  const [revision, setRevision] = useState(0);
  const refreshPage = () => setRevision(value => value + 1);
  const lostItems = lists.lostItems ?? EMPTY_LIST;
  const foundItems = lists.foundItems ?? EMPTY_LIST;
  const myLost = lists.myLost ?? EMPTY_LIST;
  const myFound = lists.myFound ?? EMPTY_LIST;
  const matches = lists.matches ?? EMPTY_LIST;
  const notifications = lists.notifications ?? EMPTY_LIST;
  const loading = pageLists[page].some(key => lists[key] === undefined);
  const failed = pageLists[page].some(key => lists[key] === null);
  const [error, setError] = useState('');
  const [toast, setToast] = useState('');
  const [listErrors, setListErrors] = useState({});
  const [deleting, setDeleting] = useState(false);
  const [claimTab, setClaimTab] = useState('Submitted');
  const [reportTab, setReportTab] = useState('All');
  const [noteTab, setNoteTab] = useState('All');
  const [filters, setFilters] = useState({});
  const [editing, setEditing] = useState(null);
  const [photo, setPhoto] = useState(null);
  const [search, setSearch] = useState('');
  const [reportType, setReportType] = useState('lost');
  const [submitting, setSubmitting] = useState(false);

  const [form, setForm] = useState(emptyReport);

  const showToast = useCallback((message) => {
    setToast(message);
    window.setTimeout(() => setToast(''), 3500);
  }, []);

  const login = async (credentials) => {
    const result = await api('/auth/login', {
      method: 'POST',
      body: JSON.stringify(credentials)
    });

    if (!result?.token) {
      throw new Error('Login response did not contain an authentication token.');
    }

    sessionStorage.setItem('finditToken', result.token);

    const currentUser = {
      id: result.id,
      fullName: result.fullName,
      email: result.email,
      role: result.role
    };

    sessionStorage.setItem('finditUser', JSON.stringify(currentUser));
    setExpired(false);
    setUser(currentUser);
    setPage('overview');
  };

  const register = async (details) => {
    await api('/auth/register', {
      method: 'POST',
      body: JSON.stringify(details)
    });
  };

  const logout = useCallback(() => {
    sessionStorage.removeItem('finditToken');
    sessionStorage.removeItem('finditUser');

    setUser(null);
    setEditing(null);
    setPhoto(null);
    setForm(emptyReport());
    setToast('');
    setPage('overview');
    setLists({});
    setListErrors({});
    setMobileNav(false);
    setError('');
    setSearch('');
    setFilters({});
    setClaimTab('Submitted');
    setNoteTab('All');
    setReportTab('All');
  }, []);

  useEffect(() => {
    if (!user) return;
    const expire = () => {
      logout();
      setExpired(true);
    };
    const onFocus = () => {
      if (!document.hidden) setRevision(value => value + 1);
    };
    window.addEventListener('findit:expired', expire);
    window.addEventListener('focus', onFocus);
    return () => {
      window.removeEventListener('findit:expired', expire);
      window.removeEventListener('focus', onFocus);
    };
  }, [user, logout]);

  useEffect(() => {
    if (!user) return;
    const controller = new AbortController();
    const { signal } = controller;
    const keys = [...new Set([...pageLists[page], 'notifications'])];
    const timer = window.setTimeout(async () => {
      const results = await Promise.allSettled(keys.map(async key =>
        unwrap(await api(endpoints[key], { signal }))
      ));
      if (signal.aborted) return;
      const updates = {};
      const errors = {};
      keys.forEach((key, index) => {
        const result = results[index];
        if (result.status === 'rejected') errors[key] = result.reason?.message || 'Request failed';
        updates[key] = result.status === 'fulfilled' ? result.value : null;
      });
      setListErrors(errors);
      setLists(previous => ({ ...previous, ...updates }));
    }, 0);
    return () => {
      window.clearTimeout(timer);
      controller.abort();
    };
  }, [user, page, revision]);

  useEffect(() => {
    if (!mobileNav) return;
    const desktop = window.matchMedia('(min-width: 901px)');
    const close = () => setMobileNav(false);
    const handleKey = event => {
      if (event.key === 'Escape') close();
    };
    document.querySelector('.mobile-close')?.focus();
    desktop.addEventListener('change', close);
    window.addEventListener('keydown', handleKey);
    return () => {
      desktop.removeEventListener('change', close);
      window.removeEventListener('keydown', handleKey);
      document.querySelector('.mobile-menu')?.focus();
    };
  }, [mobileNav]);

  const unreadCount = lists.notifications?.filter(n => !n.read).length;

  const ownReports = useMemo(() => [
    ...myLost.map(item => ({ ...item, _type: 'lost' })),
    ...myFound.map(item => ({ ...item, _type: 'found' }))
  ], [myLost, myFound]);

  const community = page === 'lost' ? lostItems : foundItems;
  const filtered = community.filter(item =>
    [item.itemName,item.category,item.colour,item.location,item.brand].some(value =>
      (value || '').toLowerCase().includes(search.trim().toLowerCase())
    ) && Object.entries(filters).every(([key,value]) => !value || item[key] === value)
  );
  const reports = ownReports.filter(item => reportTab === 'All' || item._type === reportTab.toLowerCase());
  const notes = notifications.filter(note => noteTab === 'All' || note.read === (noteTab === 'Read'));

  function editReport(item) {
    goTo('report');
    setEditing(item.id);
    setReportType(item._type);
    setForm({
      itemName: item.itemName, category: item.category, colour: item.colour,
      brand: item.brand || '', description: item.description || '',
      location: item.location, date: item.dateLost || item.dateFound
    });
    setPhoto({ imageUrl: item.imageUrl, imagePublicId: item.imagePublicId });
  }

  function goTo(next) {
    if (submitting) return;
    setFilters({});
    setReportTab('All');
    setNoteTab('All');
    setEditing(null);
    setPhoto(null);
    setForm(emptyReport());
    window.scrollTo(0, 0);
    setPage(next);
    setError('');
    setSearch('');
    setMobileNav(false);
  }

  async function submitReport(event) {
    event.preventDefault();
    setSubmitting(true);
    setError('');

    const dateKey = reportType === 'lost' ? 'dateLost' : 'dateFound';

    const payload = {
      itemName: form.itemName.trim(),
      description: form.description.trim(),
      category: form.category,
      colour: form.colour.trim(),
      brand: form.brand.trim(),
      location: form.location.trim(),
      [dateKey]: form.date
    };

    try {
      if (!payload.itemName || !payload.colour || !payload.location) {
        throw new Error('Enter a name, colour and location.');
      }
      let image = photo;
      if (photo?.file) {
        const data = new FormData();
        data.append('image', photo.file);
        image = await api('/images/upload', { method: 'POST', body: data });
        if (!image?.imageUrl || !image.imagePublicId) throw new Error('Image upload failed.');
        setPhoto(image);
      }
      payload.imageUrl = image?.imageUrl || null;
      payload.imagePublicId = image?.imagePublicId || null;
      await api('/items/' + reportType + (editing ? '/' + editing : ''), {
        method: editing ? 'PUT' : 'POST',
        body: JSON.stringify(payload)
      });
      setForm(emptyReport());
      setPhoto(null);
      setEditing(null);
      showToast(editing ? 'Report updated.' : 'Report submitted.');
      setLists(current => ({ ...current, myLost: undefined, myFound: undefined }));
      setPage('reports');
      window.scrollTo(0, 0);
    } catch (e) {
      setError(e.message || 'Could not submit the report.');
    } finally {
      setSubmitting(false);
    }
  }

  async function deleteReport(type, id) {
    if (deleting) return;
    if (!window.confirm('Delete this report and its unclaimed matches? Reports with claims will be kept. This cannot be undone.')) {
      return;
    }

    setDeleting(true);
    setError('');
    try {
      await api(`/items/${type}/${id}`, {
        method: 'DELETE'
      });

      const key = type === 'lost' ? 'myLost' : 'myFound';
      setLists(current => ({
        ...current,
        [key]: current[key]?.filter(item => item.id !== id),
        matches: undefined,
        [type + 'Items']: undefined
      }));
      showToast('Report deleted successfully.');

      refreshPage();
    } catch (e) {
      setError('Could not delete the report. ' + e.message);
      window.scrollTo(0, 0);
    } finally {
      setDeleting(false);
    }
  }

  async function markRead(id) {
    try {
      await api(`/notifications/${id}/read`, {
        method: 'PUT'
      });

      setLists(current => ({
        ...current,
        notifications: current.notifications?.map(note =>
          note.id === id ? { ...note, read: true } : note
        )
      }));
    } catch (e) {
      setError(e.message || 'Could not update notification.');
    }
  }

  if (!user) {
    return <AuthScreen expired={expired} onLogin={login} onRegister={register}/>;
  }

  const currentNav = NAV.find(n => n.id === page);
  const pageName = currentNav?.label || 'Overview';

  return (
    <div className="app-frame">
      <aside id="navigation" className={`sidebar ${mobileNav ? 'sidebar-open' : ''}`}>
        <div className="sidebar-brand">
          <div className="brand-mark">F</div>
          <span>findit</span>
          <small>COMMUNITY</small>
          <button
            className="mobile-close"
            onClick={() => setMobileNav(false)}
            aria-label="Close navigation"
          >
            <Icon name="close"/>
          </button>
        </div>

        <div className="nav-caption">WORKSPACE</div>

        <nav className="primary-nav">
          {NAV.map(item => (
            <button
              key={item.id}
              aria-current={page === item.id ? "page" : undefined}
              className={`nav-item ${page === item.id ? 'selected' : ''}`}
              onClick={() => goTo(item.id)}
            >
              <Icon name={item.icon} size={18}/>
              <span>{item.label}</span>

              {item.id === 'notifications' && unreadCount > 0 && (
                <b className="nav-badge">{unreadCount}</b>
              )}

              {page === item.id && <i/>}
            </button>
          ))}
        </nav>

        <div className="sidebar-bottom">
          <div className="sidebar-help">
            <div className="help-icon">
              <Icon name="spark" size={17}/>
            </div>
            <strong>Good things get found.</strong>
            <span>Every report helps your community.</span>
          </div>

          <div className="user-profile">
            <div className="user-avatar">
              {(user.fullName || 'U').charAt(0).toUpperCase()}
            </div>

            <div className="user-meta">
              <strong>{user.fullName}</strong>
              <span>{user.role || 'USER'}</span>
            </div>

            <button
              className="logout-icon" disabled={submitting}
              onClick={logout}
              title="Log out"
            >
              <Icon name="logout" size={17}/>
            </button>
          </div>
        </div>
      </aside>

      {mobileNav && (
        <button
          className="mobile-scrim"
          onClick={() => setMobileNav(false)}
          aria-label="Close menu"
        />
      )}

      <main className="main-column" inert={mobileNav}>
        <header className="top-header">
          <div className="top-header-left">
            <button
              className="mobile-menu"
              onClick={() => setMobileNav(true)}
              aria-label="Open navigation" aria-controls="navigation" aria-expanded={mobileNav}
            >
              <Icon name="menu"/>
            </button>

            <div className="breadcrumb">
              <span>Workspace</span>
              <b>/</b>
              <strong>{pageName}</strong>
            </div>
          </div>

          <div className="top-header-right">


            <button
              className="header-avatar"
              onClick={() => goTo('notifications')}
              title="Notifications"
            >
              <Icon name="bell" size={18}/>
              {unreadCount ?? '\u2014'} unread
            </button>

            <div className="header-user">
              <strong>{user.fullName}</strong>
              <span>{user.role || 'Community member'}</span>
            </div>
          </div>
        </header>

        <div className="page-wrap">
          {error && (
            <div role="alert" className="alert error-alert page-alert">
              <span>{error}</span>
              <button onClick={() => setError('')}>
                <Icon name="close" size={15}/>
              </button>
            </div>
          )}

          {failed && (
            <div className="alert error-alert" role="alert">
              <div>{pageLists[page].filter(key => lists[key] === null).map(key => (
                <p key={key}>
                  Could not load {({ submitted: 'submitted claims', received: 'received claims',
                    matches: 'matches', myLost: 'your lost reports', myFound: 'your found reports',
                    foundItems: 'found reports', lostItems: 'lost reports', notifications: 'notifications'
                  })[key]}. {listErrors[key]}
                </p>
              ))}</div>
              <button onClick={refreshPage}>Retry</button>
            </div>
          )}
          {loading && (
            <div className="loading-indicator" role="status">
              <span/> Updating your workspace…
            </div>
          )}

          {page === 'overview' && (
            <>
              <section className="welcome-banner">
                <div className="welcome-copy">
                  <div className="welcome-tag">
                    <Icon name="spark" size={14}/>
                    YOUR COMMUNITY LOST & FOUND
                  </div>

                  <h1>
                    Good to see you, {user.fullName?.split(' ')[0] || 'there'}.
                  </h1>

                  <p>
                    Let's help lost belongings find their way back home.
                  </p>

                  <button
                    className="button-white"
                    onClick={() => goTo('report')}
                  >
                    <Icon name="plus" size={17}/>
                    Create a report
                  </button>
                </div>

                <div className="welcome-art" aria-hidden="true">
                  <div className="art-circle circle-a"/>
                  <div className="art-circle circle-b"/>
                  <div className="art-card">
                    <div className="art-card-icon">
                      <Icon name="search" size={27}/>
                    </div>
                    <span>Find what matters</span>
                    <b>One community. Better reunions.</b>
                  </div>
                  <div className="art-spark spark-a"><Icon name="spark"/></div>
                  <div className="art-spark spark-b"><Icon name="spark"/></div>
                </div>
              </section>

              <div className="section-row">
                <div>
                  <h2>Your workspace</h2>
                  <p>A quick look at community activity.</p>
                </div>

                <button className="subtle-button" onClick={refreshPage}>
                  <Icon name="refresh" size={15}/>
                  Refresh
                </button>
              </div>

              <section className="stats-grid">
                <StatCard
                  label="Lost reports"
                  value={lists.lostItems?.length ?? '\u2014'}
                  icon="search"
                  tone="lavender"
                  footnote="Items reported missing"
                />

                <StatCard
                  label="Found reports"
                  value={lists.foundItems?.length ?? '\u2014'}
                  icon="check"
                  tone="mint"
                  footnote="Items found by the community"
                />

                <StatCard
                  label="Your reports"
                  value={lists.myLost && lists.myFound ? ownReports.length : '\u2014'}
                  icon="file"
                  tone="peach"
                  footnote="Reports submitted by you"
                />

                <StatCard
                  label="Potential matches"
                  value={lists.matches?.length ?? '\u2014'}
                  icon="match"
                  tone="sky"
                  footnote="Possible lost & found links"
                />
              </section>

              <div className="dashboard-columns">
                <section className="content-card recent-card">
                  <div className="card-heading">
                    <div>
                      <h2>Recently reported</h2>
                      <p>Latest items from your community</p>
                    </div>

                    <button
                      className="inline-link"
                      onClick={() => goTo('lost')}
                    >
                      Explore items <Icon name="arrow" size={15}/>
                    </button>
                  </div>

                  <div className="recent-list">
                    {[
                      ...lostItems.slice(0, 3).map(i => ({...i, _type:'lost'})),
                      ...foundItems.slice(0, 3).map(i => ({...i, _type:'found'}))
                    ].slice(0, 5).map((item, index) => (
                      <div
                        className="recent-item"
                        key={`${item._type}-${item.id ?? index}`}
                      >
                        <div className={`recent-thumb ${item._type}`}>
                          {item.imageUrl
                            ? <img src={item.imageUrl} alt={item.itemName}/>
                            : <Icon name="image" size={19}/>}
                        </div>

                        <div className="recent-item-copy">
                          <strong>{item.itemName}</strong>
                          <span>
                            <Icon name="pin" size={12}/>
                            {item.location || 'Location not provided'}
                          </span>
                        </div>

                        <span className={`mini-type ${item._type}`}>
                          {item._type}
                        </span>
                      </div>
                    ))}

                    {!loading && !failed && lostItems.length + foundItems.length === 0 && (
                      <div className="inline-empty">
                        No community reports have been added yet.
                      </div>
                    )}
                  </div>
                </section>

                <section className="content-card action-card">
                  <div className="card-heading">
                    <div>
                      <h2>Quick actions</h2>
                      <p>Make something happen today.</p>
                    </div>
                  </div>

                  <button
                    className="action-row"
                    onClick={() => {
                      setReportType('lost');
                      goTo('report');
                    }}
                  >
                    <span className="action-icon lost-action">
                      <Icon name="search"/>
                    </span>
                    <span>
                      <strong>Report a lost item</strong>
                      <small>Tell the community what is missing</small>
                    </span>
                    <Icon name="arrow" size={16}/>
                  </button>

                  <button
                    className="action-row"
                    onClick={() => {
                      setReportType('found');
                      goTo('report');
                    }}
                  >
                    <span className="action-icon found-action">
                      <Icon name="check"/>
                    </span>
                    <span>
                      <strong>Report a found item</strong>
                      <small>Help return something to its owner</small>
                    </span>
                    <Icon name="arrow" size={16}/>
                  </button>

                  <button
                    className="action-row"
                    onClick={() => goTo('matches')}
                  >
                    <span className="action-icon match-action">
                      <Icon name="match"/>
                    </span>
                    <span>
                      <strong>Review your matches</strong>
                      <small>See possible item matches</small>
                    </span>
                    <Icon name="arrow" size={16}/>
                  </button>
                </section>
              </div>
            </>
          )}

          {page === 'report' && (
            <>
              <PageTitle
                eyebrow="COMMUNITY CONTRIBUTION"
                title={editing ? "Edit report" : "Create a report"}
                description="A few details can help someone find what they've lost."
              />

              <section className="content-card report-card">
                <div className="report-type-switch" hidden={!!editing}>
                  <button
                    className={reportType === 'lost' ? 'active lost-active' : ''}
                    onClick={() => setReportType('lost')}
                  >
                    <Icon name="search" size={17}/>
                    I lost something
                  </button>

                  <button
                    className={reportType === 'found' ? 'active found-active' : ''}
                    onClick={() => setReportType('found')}
                  >
                    <Icon name="check" size={17}/>
                    I found something
                  </button>
                </div>

                <form onSubmit={submitReport}><fieldset disabled={submitting}>
                  <div className="form-intro">
                    <h2>
                      {reportType === 'lost'
                        ? 'Tell us what went missing'
                        : 'Tell us what you found'}
                    </h2>
                    <p>Fields marked with an asterisk are required.</p>
                  </div>

                  <div className="form-grid">
                    <div className="form-field full-field">
                      <label htmlFor="report-itemName">Item name <b>*</b></label>
                      <input id="report-itemName"
                        required
                        value={form.itemName}
                        onChange={e => setForm({...form, itemName:e.target.value})}
                        placeholder="e.g. Navy blue backpack"
                      />
                    </div>

                    <div className="form-field">
                      <label htmlFor="report-category">Category <b>*</b></label>
                      <select id="report-category"
                        required
                        value={form.category}
                        onChange={e => setForm({...form, category:e.target.value})}
                      >
                        <option value="">Choose a category</option>
                        {[...new Set([form.category,
                          'Electronics','Documents','Accessories','Bags',
                          'Clothing','Keys','Wallet','Jewellery','Other'
                        ].filter(Boolean))].map(x => <option key={x}>{x}</option>)}
                      </select>
                    </div>

                    <div className="form-field">
                      <label htmlFor="report-colour">Colour <b>*</b></label>
                      <input id="report-colour"
                        required
                        value={form.colour}
                        onChange={e => setForm({...form, colour:e.target.value})}
                        placeholder="e.g. Navy blue"
                      />
                    </div>

                    <div className="form-field">
                      <label htmlFor="report-brand">Brand</label>
                      <input id="report-brand"
                        value={form.brand}
                        onChange={e => setForm({...form, brand:e.target.value})}
                        placeholder="e.g. Wildcraft"
                      />
                    </div>

                    <div className="form-field">
                      <label>
                        {reportType === 'lost' ? 'Date lost' : 'Date found'} <b>*</b>
                      </label>
                      <input
                        type="date"
                        required
                        value={form.date}
                        onChange={e => setForm({...form, date:e.target.value})}
                      />
                    </div>

                    <div className="form-field full-field">
                      <label htmlFor="report-location">Location <b>*</b></label>
                      <input id="report-location"
                        required
                        value={form.location}
                        onChange={e => setForm({...form, location:e.target.value})}
                        placeholder="Where was it lost or found?"
                      />
                    </div>

                    <div className="form-field full-field">
                      <label htmlFor="report-description">Description</label>
                      <textarea id="report-description"
                        rows="4"
                        value={form.description}
                        onChange={e => setForm({...form, description:e.target.value})}
                        placeholder="Add distinguishing details such as size, marks, contents or where it was last seen…"
                      />
                    </div>
                  </div>

                  <Photo photo={photo} change={setPhoto}/>
                  <div className="form-footer">
                    <span>
                      <Icon name="spark" size={14}/>
                      Clear details make matching more effective.
                    </span>

                    <div>
                      <button
                        type="button"
                        className="button-secondary"
                        onClick={() => goTo(editing ? 'reports' : 'overview')}
                      >
                        Cancel
                      </button>

                      <button
                        className="button-primary"
                        disabled={submitting}
                      >
                        {submitting ? 'Saving...' : editing ? 'Save changes' : 'Submit report'}
                        <Icon name="arrow" size={16}/>
                      </button>
                    </div>
                  </div>
                </fieldset></form>
              </section>
            </>
          )}

          {!failed && !loading && (page === 'lost' || page === 'found') && (
            <>
              <PageTitle
                eyebrow="COMMUNITY MARKETPLACE"
                title={page === 'lost' ? 'Lost items' : 'Found items'}
                description={
                  page === 'lost'
                    ? 'Browse items that community members are looking for.'
                    : 'Explore items that kind people have found.'
                }
                action={
                  <button
                    className="button-primary"
                    onClick={() => {
                      setReportType(page);
                      goTo('report');
                    }}
                  >
                    <Icon name="plus" size={16}/>
                    Create report
                  </button>
                }
              />

              <Filters items={community} filters={filters} update={setFilters} clear={() => {setFilters({}); setSearch("");}}/>
              <div className="browse-toolbar">
                <div className="search-control">
                  <Icon name="search" size={18}/>
                  <input
                    aria-label="Search reports" type="search" value={search}
                    onChange={e => setSearch(e.target.value)}
                    placeholder="Search item, colour, category or location…"
                  />

                </div>

                <span className="result-count">
                  {filtered.length} results
                </span>
              </div>

              <div className="item-grid">
                {filtered.map(item => (
                  <ItemCard key={item.id} item={item} type={page}/>
                ))}
              </div>

              {filtered.length === 0 && (
                <EmptyState
                  icon="search"
                  title="No items found"
                  text={
                    search || Object.values(filters).some(Boolean)
                      ? 'Try a different search term.'
                      : 'There are no reports in this section yet.'
                  }
                  action={
                    <button
                      className="button-primary"
                      onClick={() => {
                        setReportType(page);
                        goTo('report');
                      }}
                    >
                      Create a report
                    </button>
                  }
                />
              )}
            </>
          )}

          {lists.myLost && lists.myFound && page === 'reports' && (
            <>
              <PageTitle
                eyebrow="YOUR ACTIVITY"
                title="My reports"
                description="Manage the lost and found reports you've submitted."
                action={
                  <button className="button-primary" onClick={() => goTo('report')}>
                    <Icon name="plus" size={16}/>
                    New report
                  </button>
                }
              />

              <div className="report-summary">
                <div><span>Lost reports</span><strong>{myLost.length}</strong></div>
                <div><span>Found reports</span><strong>{myFound.length}</strong></div>
                <div><span>Total reports</span><strong>{ownReports.length}</strong></div>
              </div>

              <Tabs options={["All","Lost","Found"]} value={reportTab} change={setReportTab}/>
              <div className="item-grid">
                {reports.map(item => (
                  <ItemCard
                    key={`${item._type}-${item.id}`}
                    item={item}
                    type={item._type}
                    onEdit={() => editReport(item)}
                    deleting={deleting}
                    onDelete={() => deleteReport(item._type, item.id)}
                  />
                ))}
              </div>

              {reports.length === 0 && (
                <EmptyState
                  icon="file"
                  title="You haven't reported anything yet"
                  text="Your submitted lost and found reports will appear here."
                  action={
                    <button className="button-primary" onClick={() => goTo('report')}>
                      Create a report
                    </button>
                  }
                />
              )}
            </>
          )}

          {page === 'profile' && <Profile user={user} logout={logout} notify={showToast}/>}
          {page === 'claims' && <Claims lists={lists} refresh={refreshPage} notify={showToast}
            tab={claimTab} setTab={setClaimTab}/>}
          {lists.matches && page === 'matches' && (
            <>
              <PageTitle
                eyebrow="SMART DISCOVERY"
                title="Your matches"
                description="Potential connections between lost and found item reports."
                action={
                  <button className="button-secondary" onClick={refreshPage}>
                    <Icon name="refresh" size={15}/>
                    Refresh
                  </button>
                }
              />

              <div className="report-summary">
                <div><span>Total matches</span><strong>{matches.length}</strong></div>
                <div>
                  <span>High confidence</span>
                  <strong>{matches.filter(m => m.status !== 'REJECTED' && m.matchLevel === 'HIGH').length}</strong>
                </div>
                <div>
                  <span>Pending review</span>
                  <strong>{matches.filter(m => m.status === 'PENDING').length}</strong>
                </div>
              </div>

              <div className="matches-grid" aria-label="Match history">
                {matches.map(match => (
                  <article className="match-card" key={match.id}>
                    <div className="match-topline">
                      <span>{match.status === "REJECTED" ? "Inactive match" : match.status === "CONFIRMED" ? "Confirmed match" : "Potential match"} <b>#{match.id}</b></span>
                      <span className={`confidence ${String(match.status === "REJECTED" ? "" : match.matchLevel || '').toLowerCase()}`}>
                        {match.status === 'REJECTED' ? 'CLOSED' : match.matchLevel || 'MATCH'}
                      </span>
                    </div>

                    <div className="match-score-line">
                      <strong>{match.similarityScore ?? 0}<small>%</small></strong>
                      <span>similarity score</span>
                    </div>

                    <div className="score-bar">
                      <i style={{
                        width: `${Math.max(0, Math.min(100, Number(match.similarityScore) || 0))}%`
                      }}/>
                    </div>

                    <div className="match-pair">
                      <div className="match-side">
                        {match.lostItemImageUrl && <img src={match.lostItemImageUrl} alt="lost item"/>}
                        <span className="match-label lost-label">LOST ITEM</span>
                        <strong>{match.lostItemName || 'Lost item'}</strong>
                        <small>Report #{match.lostItemId ?? '—'}</small>
                      </div>

                      <div className="match-middle">
                        <Icon name="match" size={20}/>
                      </div>

                      <div className="match-side">
                        {match.foundItemImageUrl && <img src={match.foundItemImageUrl} alt="found item"/>}
                        <span className="match-label found-label">FOUND ITEM</span>
                        <strong>{match.foundItemName || 'Found item'}</strong>
                        <small>Report #{match.foundItemId ?? '—'}</small>
                      </div>
                    </div>

                    <MatchActions match={match}
                      submitted={lists.submitted}
                      eligible={user.role === 'USER' && myLost.some(item => item.id === match.lostItemId)}
                      items={[lostItems.find(i => i.id === match.lostItemId), foundItems.find(i => i.id === match.foundItemId)]}
                      done={() => {
                        setClaimTab('Submitted');
                        showToast('Claim submitted.');
                        goTo('claims');
                      }}/>
                    <div className="match-footer">
                      <span>Status: <b>{match.status || 'PENDING'}</b></span>
                      <span>
                        {match.createdAt
                          ? new Date(match.createdAt).toLocaleDateString()
                          : ''}
                      </span>
                    </div>
                  </article>
                ))}
              </div>

              {matches.length === 0 && (
                <EmptyState
                  icon="match"
                  title="No matches just yet"
                  text="When our matching service finds a possible connection, it will appear here."
                />
              )}
            </>
          )}

          {!failed && !loading && page === 'notifications' && (
            <>
              <PageTitle
                eyebrow="STAY IN THE LOOP"
                title="Notifications"
                description="Updates about your reports and potential matches."
                action={
                  <button className="button-secondary" onClick={refreshPage}>
                    <Icon name="refresh" size={15}/>
                    Refresh
                  </button>
                }
              />

              <div className="report-summary">
                <div><span>All notifications</span><strong>{notifications.length}</strong></div>
                <div><span>Unread</span><strong>{unreadCount}</strong></div>
                <div>
                  <span>Read</span>
                  <strong>{notifications.length - unreadCount}</strong>
                </div>
              </div>

              <Tabs options={["All","Unread","Read"]} value={noteTab} change={setNoteTab}/>
              <div className="notification-feed">
                {notes.map(note => (
                  <article
                    className={`notification-row ${note.read ? '' : 'unread'}`}
                    key={note.id}
                  >
                    <div className="notification-symbol">
                      <Icon name={note.read ? 'bell' : 'spark'} size={18}/>
                    </div>

                    <div className="notification-content">
                      <div className="notification-heading">
                        <strong>{({ MATCH_FOUND: 'New match', CLAIM_SUBMITTED: 'Claim received', CLAIM_APPROVED: 'Claim approved', CLAIM_REJECTED: 'Claim rejected', CLAIM_RETURNED: 'Handover confirmed' })[note.type] || 'Update'}</strong>
                        {!note.read && <span>NEW</span>}
                      </div>

                      <p>{note.message}</p>
                      <div className="actions">
                        {note.type === 'MATCH_FOUND' && <button className="inline-link" onClick={() => goTo('matches')}>View matches</button>}
                        {note.type?.startsWith('CLAIM_') && <button className="inline-link" onClick={() => {
                          setClaimTab(note.type === 'CLAIM_SUBMITTED' ? 'Received' : 'Submitted');
                          goTo('claims');
                        }}>View claims</button>}
                      </div>

                      <small>
                        {note.createdAt
                          ? new Date(note.createdAt).toLocaleString()
                          : 'Date unavailable'}
                      </small>
                    </div>

                    {!note.read && (
                      <button
                        className="mark-read"
                        onClick={() => markRead(note.id)}
                      >
                        Mark as read
                      </button>
                    )}
                  </article>
                ))}
              </div>

              {notes.length === 0 && (
                <EmptyState
                  icon="bell"
                  title="No notifications in this view"
                  text="New updates about your reports and matches will show up here."
                />
              )}
            </>
          )}
        </div>
      </main>

      {toast && (
        <div className="toast-message">
          <Icon name="check"/>{toast}
        </div>
      )}
    </div>
  );
}
