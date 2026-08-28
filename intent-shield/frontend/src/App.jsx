import React, { useState, useEffect } from 'react';
import { 
  AreaChart, Area, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer,
  PieChart, Pie, Cell
} from 'recharts';
import { 
  Shield, Activity, CheckCircle, XCircle, AlertTriangle, 
  CreditCard, Plus, RefreshCw, Play, Sliders, LogOut
} from 'lucide-react';

export default function App() {
  const [token, setToken] = useState(localStorage.getItem('token') || '');
  const [user, setUser] = useState(localStorage.getItem('username') || '');
  const [isRegistering, setIsRegistering] = useState(false);
  const [authError, setAuthError] = useState('');
  
  // Auth Form Fields
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [role, setRole] = useState('ROLE_SUPERVISOR');

  // App State
  const [intents, setIntents] = useState([]);
  const [newIntentText, setNewIntentText] = useState('Allow Logi up to $100 for electronics expiring in 5 days');
  const [sessions, setSessions] = useState([]);
  const [selectedSessionId, setSelectedSessionId] = useState('');
  const [decisions, setDecisions] = useState([]);
  const [activeModalDecision, setActiveModalDecision] = useState(null);
  const [checkoutUrl, setCheckoutUrl] = useState('');
  
  // Simulator State
  const [isSimulator, setIsSimulator] = useState(false);
  const [simAmount, setSimAmount] = useState('');
  const [simId, setSimId] = useState('');

  useEffect(() => {
    // Check if we are on the simulator path
    if (window.location.pathname === '/payment-simulator' || window.location.search.includes('payment-simulator') || window.location.href.includes('payment-simulator')) {
      setIsSimulator(true);
      const params = new URLSearchParams(window.location.search);
      setSimAmount(params.get('amount') || '0.00');
      setSimId(params.get('id') || '');
    }
  }, []);

  useEffect(() => {
    if (token && !isSimulator) {
      fetchIntents();
      fetchSessions();
      fetchDecisions();
    }
  }, [token, isSimulator]);

  const handleLogout = () => {
    localStorage.removeItem('token');
    localStorage.removeItem('username');
    setToken('');
    setUser('');
  };

  const handleRegister = async (e) => {
    e.preventDefault();
    setAuthError('');
    try {
      const res = await fetch('/api/auth/register', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ username, password, role })
      });
      if (res.ok) {
        setIsRegistering(false);
        alert('Registration successful! Please login.');
      } else {
        const text = await res.text();
        setAuthError(text || 'Registration failed');
      }
    } catch (err) {
      setAuthError('Connection error');
    }
  };

  const handleLogin = async (e) => {
    e.preventDefault();
    setAuthError('');
    try {
      const res = await fetch('/api/auth/login', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ username, password })
      });
      if (res.ok) {
        const data = await res.json();
        localStorage.setItem('token', data.token);
        localStorage.setItem('username', data.username);
        setToken(data.token);
        setUser(data.username);
      } else {
        setAuthError('Invalid credentials');
      }
    } catch (err) {
      setAuthError('Connection error');
    }
  };

  const fetchIntents = async () => {
    try {
      const res = await fetch('/api/intents', {
        headers: { 'Authorization': `Bearer ${token}` }
      });
      if (res.ok) {
        const data = await res.json();
        setIntents(data);
      }
    } catch (err) {
      console.error(err);
    }
  };

  const fetchSessions = async () => {
    try {
      const res = await fetch('/api/sessions', {
        headers: { 'Authorization': `Bearer ${token}` }
      });
      if (res.ok) {
        const data = await res.json();
        setSessions(data);
        if (data.length > 0 && !selectedSessionId) {
          setSelectedSessionId(data[0].id);
        }
      }
    } catch (err) {
      console.error(err);
    }
  };

  const fetchDecisions = async () => {
    try {
      const res = await fetch('/api/decisions', {
        headers: { 'Authorization': `Bearer ${token}` }
      });
      if (res.ok) {
        const data = await res.json();
        setDecisions(data.reverse()); // Show newest first
      }
    } catch (err) {
      console.error(err);
    }
  };

  const deployGate = async (e) => {
    e.preventDefault();
    if (!newIntentText) return;
    try {
      const res = await fetch('/api/intents', {
        method: 'POST',
        headers: { 
          'Content-Type': 'application/json',
          'Authorization': `Bearer ${token}`
        },
        body: JSON.stringify({ rawText: newIntentText })
      });
      if (res.ok) {
        setNewIntentText('');
        fetchIntents();
      }
    } catch (err) {
      console.error(err);
    }
  };

  const createNewSession = async () => {
    try {
      const res = await fetch('/api/sessions', {
        method: 'POST',
        headers: { 'Authorization': `Bearer ${token}` }
      });
      if (res.ok) {
        const data = await res.json();
        setSessions([...sessions, data]);
        setSelectedSessionId(data.id);
      }
    } catch (err) {
      console.error(err);
    }
  };

  const proposeMockAction = async (item) => {
    if (!selectedSessionId) {
      alert('Please create or select a session first.');
      return;
    }
    try {
      const res = await fetch(`/api/sessions/${selectedSessionId}/actions`, {
        method: 'POST',
        headers: { 
          'Content-Type': 'application/json',
          'Authorization': `Bearer ${token}`
        },
        body: JSON.stringify(item)
      });
      if (res.ok) {
        fetchDecisions();
      }
    } catch (err) {
      console.error(err);
    }
  };

  const handleManualOverride = async (decisionId, overrideStatus) => {
    try {
      const res = await fetch('/api/approvals', {
        method: 'POST',
        headers: { 
          'Content-Type': 'application/json',
          'Authorization': `Bearer ${token}`
        },
        body: JSON.stringify({
          decisionId,
          status: overrideStatus,
          notes: 'Supervisor manual override execution.'
        })
      });
      if (res.ok) {
        const paymentData = await res.json();
        fetchDecisions();
        if (overrideStatus === 'APPROVED' && paymentData && paymentData.razorpayOrderId) {
          const [_, linkUrl] = paymentData.razorpayOrderId.split('|');
          setCheckoutUrl(linkUrl);
        } else {
          setActiveModalDecision(null);
        }
      }
    } catch (err) {
      console.error(err);
    }
  };

  // Payment Simulator confirm callback
  const completeSimulatedPayment = async (status) => {
    try {
      const res = await fetch('/api/payments/simulate-callback', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ id: simId, status })
      });
      if (res.ok) {
        alert(`Payment transaction finished with status: ${status}. Returning to dashboard.`);
        window.location.href = '/';
      }
    } catch (err) {
      console.error(err);
    }
  };

  // Charts Math
  const getRiskCurveData = () => {
    return decisions.slice().reverse().map((d, index) => ({
      index: index + 1,
      risk: d.riskScore,
      item: d.action.description
    }));
  };

  const getComplianceData = () => {
    let approved = 0;
    let blocked = 0;
    let pending = 0;

    decisions.forEach(d => {
      if (d.status === 'APPROVED') approved++;
      else if (d.status === 'BLOCKED') blocked++;
      else pending++;
    });

    return [
      { name: 'Approved', value: approved, color: '#10b981' },
      { name: 'Blocked', value: blocked, color: '#ef4444' },
      { name: 'Pending', value: pending, color: '#f59e0b' }
    ];
  };

  if (isSimulator) {
    return (
      <div style={{ minHeight: '100vh', display: 'flex', justifyContent: 'center', alignItems: 'center', backgroundColor: '#0b0f19' }}>
        <div className="card" style={{ width: '100%', maxWidth: '480px', textAlign: 'center', border: '1px solid #10b981' }}>
          <div style={{ color: '#10b981', marginBottom: '1rem' }}>
            <Shield size={48} style={{ margin: '0 auto' }} />
          </div>
          <h2 style={{ color: '#f8fafc', fontSize: '1.5rem', marginBottom: '0.5rem' }}>Hosted Razorpay Checkout Simulator</h2>
          <p style={{ color: '#94a3b8', fontSize: '0.9rem', marginBottom: '1.5rem' }}>Basic Auth Secure Payment Gateway Link</p>
          
          <div style={{ backgroundColor: '#1e293b', padding: '1rem', borderRadius: '8px', marginBottom: '1.5rem', borderLeft: '4px solid #10b981' }}>
            <p style={{ margin: '0.25rem 0', color: '#94a3b8' }}>Merchant: <strong style={{ color: '#f8fafc' }}>IntentShield AI Gateways</strong></p>
            <p style={{ margin: '0.25rem 0', color: '#94a3b8' }}>Payment Link ID: <strong style={{ color: '#f8fafc' }}>{simId}</strong></p>
            <h3 style={{ margin: '0.5rem 0 0 0', color: '#10b981', fontSize: '1.75rem' }}>${simAmount}</h3>
          </div>

          <div style={{ display: 'flex', gap: '1rem', justifyContent: 'center' }}>
            <button className="btn btn-success" onClick={() => completeSimulatedPayment('PAID')} style={{ flex: 1 }}>
              Authorize Payment (PAID)
            </button>
            <button className="btn btn-danger" onClick={() => completeSimulatedPayment('FAILED')} style={{ flex: 1 }}>
              Cancel Payment
            </button>
          </div>
        </div>
      </div>
    );
  }

  if (!token) {
    return (
      <div style={{ minHeight: '100vh', display: 'flex', justifyContent: 'center', alignItems: 'center', backgroundColor: '#0b0f19' }}>
        <div className="card" style={{ width: '100%', maxWidth: '400px' }}>
          <div style={{ textAlign: 'center', marginBottom: '1.5rem' }}>
            <Shield size={40} style={{ color: '#3b82f6', marginBottom: '0.5rem' }} />
            <h2 style={{ margin: 0, color: '#f8fafc' }}>IntentShield AI Spend Gate</h2>
            <p style={{ color: '#94a3b8', fontSize: '0.9rem', marginTop: '0.25rem' }}>Supervisor Dashboard Gateway</p>
          </div>

          {authError && (
            <div style={{ backgroundColor: '#ef444420', border: '1px solid #ef4444', color: '#ef4444', padding: '0.75rem', borderRadius: '8px', marginBottom: '1rem', fontSize: '0.9rem' }}>
              {authError}
            </div>
          )}

          <form onSubmit={isRegistering ? handleRegister : handleLogin}>
            <label style={{ display: 'block', marginBottom: '0.25rem', fontSize: '0.85rem', color: '#94a3b8' }}>Username</label>
            <input 
              type="text" 
              className="input-field" 
              value={username} 
              onChange={e => setUsername(e.target.value)} 
              required 
            />

            <label style={{ display: 'block', marginBottom: '0.25rem', fontSize: '0.85rem', color: '#94a3b8' }}>Password</label>
            <input 
              type="password" 
              className="input-field" 
              value={password} 
              onChange={e => setPassword(e.target.value)} 
              required 
            />

            {isRegistering && (
              <>
                <label style={{ display: 'block', marginBottom: '0.25rem', fontSize: '0.85rem', color: '#94a3b8' }}>Role</label>
                <select className="input-field" value={role} onChange={e => setRole(e.target.value)}>
                  <option value="ROLE_SUPERVISOR">ROLE_SUPERVISOR</option>
                  <option value="ROLE_AUDITOR">ROLE_AUDITOR</option>
                </select>
              </>
            )}

            <button type="submit" className="btn" style={{ width: '100%', marginTop: '0.5rem' }}>
              {isRegistering ? 'Register New Account' : 'Authenticate Credentials'}
            </button>
          </form>

          <p style={{ textAlign: 'center', marginTop: '1rem', fontSize: '0.85rem', color: '#94a3b8' }}>
            {isRegistering ? 'Already registered?' : 'Need supervisor credentials?'} {' '}
            <span 
              onClick={() => setIsRegistering(!isRegistering)} 
              style={{ color: '#3b82f6', cursor: 'pointer', fontWeight: 600 }}
            >
              {isRegistering ? 'Sign In' : 'Create Account'}
            </span>
          </p>
        </div>
      </div>
    );
  }

  return (
    <div style={{ minHeight: '100vh', backgroundColor: '#0b0f19' }}>
      {/* Header */}
      <header style={{ borderBottom: '1px solid var(--border-color)', backgroundColor: 'var(--bg-secondary)', padding: '1rem 2rem' }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', maxWidth: '1400px', margin: '0 auto' }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: '0.75rem' }}>
            <Shield size={32} style={{ color: '#3b82f6' }} />
            <div>
              <h1 style={{ fontSize: '1.25rem', margin: 0, fontWeight: 700 }}>IntentShield</h1>
              <p style={{ fontSize: '0.75rem', color: '#94a3b8', margin: 0 }}>AI Agent Policy Spend Gate</p>
            </div>
          </div>
          <div style={{ display: 'flex', alignItems: 'center', gap: '1rem' }}>
            <span style={{ fontSize: '0.9rem', color: '#94a3b8' }}>Active Supervisor: <strong style={{ color: '#f8fafc' }}>{user}</strong></span>
            <button className="btn btn-secondary" onClick={handleLogout} style={{ display: 'flex', alignItems: 'center', gap: '0.5rem', padding: '0.5rem 1rem' }}>
              <LogOut size={16} /> Sign Out
            </button>
          </div>
        </div>
      </header>

      <div className="container">
        {/* Row 1: Charts Dashboard */}
        <div className="grid grid-cols-3 gap-4" style={{ marginBottom: '1.5rem' }}>
          <div className="card" style={{ gridColumn: 'span 2' }}>
            <h3 style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
              <Activity size={20} style={{ color: '#3b82f6' }} />
              Agent Risk Index Curve (Recent Decisions)
            </h3>
            {decisions.length === 0 ? (
              <div style={{ height: '220px', display: 'flex', justifyContent: 'center', alignItems: 'center', color: '#94a3b8' }}>No metrics available yet. Propose item actions below.</div>
            ) : (
              <div style={{ height: '220px' }}>
                <ResponsiveContainer width="100%" height="100%">
                  <AreaChart data={getRiskCurveData()}>
                    <defs>
                      <linearGradient id="colorRisk" x1="0" y1="0" x2="0" y2="1">
                        <stop offset="5%" stopColor="#3b82f6" stopOpacity={0.4}/>
                        <stop offset="95%" stopColor="#3b82f6" stopOpacity={0}/>
                      </linearGradient>
                    </defs>
                    <CartesianGrid strokeDasharray="3 3" stroke="#334155" />
                    <XAxis dataKey="index" stroke="#94a3b8" />
                    <YAxis stroke="#94a3b8" unit="%" />
                    <Tooltip contentStyle={{ backgroundColor: '#1e293b', border: '1px solid #334155', borderRadius: '8px' }} />
                    <Area type="monotone" dataKey="risk" stroke="#3b82f6" fillOpacity={1} fill="url(#colorRisk)" name="Risk Index" />
                  </AreaChart>
                </ResponsiveContainer>
              </div>
            )}
          </div>

          <div className="card">
            <h3 style={{ marginTop: 0 }}>Compliance Distribution</h3>
            {decisions.length === 0 ? (
              <div style={{ height: '220px', display: 'flex', justifyContent: 'center', alignItems: 'center', color: '#94a3b8' }}>No data</div>
            ) : (
              <div style={{ height: '220px', display: 'flex', flexDirection: 'column', alignItems: 'center', justifyContent: 'center' }}>
                <ResponsiveContainer width="100%" height="70%">
                  <PieChart>
                    <Pie
                      data={getComplianceData()}
                      cx="50%"
                      cy="50%"
                      innerRadius={45}
                      outerRadius={65}
                      paddingAngle={4}
                      dataKey="value"
                    >
                      {getComplianceData().map((entry, index) => (
                        <Cell key={`cell-${index}`} fill={entry.color} />
                      ))}
                    </Pie>
                    <Tooltip />
                  </PieChart>
                </ResponsiveContainer>
                <div style={{ display: 'flex', gap: '1rem', marginTop: '0.5rem', fontSize: '0.8rem' }}>
                  {getComplianceData().map((entry, index) => (
                    <span key={index} style={{ display: 'flex', alignItems: 'center', gap: '0.25rem' }}>
                      <span style={{ width: '10px', height: '10px', backgroundColor: entry.color, borderRadius: '50%' }}></span>
                      {entry.name}: {entry.value}
                    </span>
                  ))}
                </div>
              </div>
            )}
          </div>
        </div>

        {/* Row 2: Control & Sandbox Console */}
        <div className="grid grid-cols-2 gap-4">
          {/* Intent Gate Control */}
          <div className="card">
            <h3 style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
              <Sliders size={20} style={{ color: '#10b981' }} />
              Active Intent Control Gate
            </h3>
            <form onSubmit={deployGate}>
              <label style={{ display: 'block', marginBottom: '0.5rem', color: '#94a3b8', fontSize: '0.9rem' }}>
                Define spending rule policy in natural language prompt:
              </label>
              <textarea 
                className="input-field" 
                rows="3" 
                value={newIntentText} 
                onChange={e => setNewIntentText(e.target.value)}
                style={{ resize: 'none' }}
                placeholder="e.g. Allow Logi up to $100 for electronics expiring in 5 days"
              />
              <button type="submit" className="btn btn-success" style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
                <Plus size={18} /> Deploy Policy Guardrail Gate
              </button>
            </form>

            <div style={{ marginTop: '1.5rem' }}>
              <h4 style={{ margin: '0 0 0.5rem 0', fontSize: '0.9rem', color: '#94a3b8' }}>Deployed Guardrails</h4>
              {intents.length === 0 ? (
                <p style={{ fontStyle: 'italic', color: '#64748b', fontSize: '0.85rem' }}>No guardrails deployed. Use the form above to add a policy.</p>
              ) : (
                <div style={{ maxHeight: '150px', overflowY: 'auto' }}>
                  {intents.map(intent => (
                    <div key={intent.id} style={{ backgroundColor: '#1e293b', border: '1px solid #334155', borderRadius: '8px', padding: '0.75rem', marginBottom: '0.5rem', fontSize: '0.85rem' }}>
                      <p style={{ margin: 0, fontWeight: 500 }}>"{intent.rawText}"</p>
                      <span style={{ color: '#64748b', fontSize: '0.75rem' }}>Deployed on {new Date(intent.createdAt).toLocaleString()}</span>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>

          {/* Session Sandbox Console */}
          <div className="card">
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '1rem' }}>
              <h3 style={{ margin: 0, display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
                <Play size={20} style={{ color: '#f59e0b' }} />
                Agent Session Console Sandbox
              </h3>
              <button className="btn btn-secondary" onClick={createNewSession} style={{ padding: '0.4rem 0.8rem', fontSize: '0.8rem', display: 'flex', alignItems: 'center', gap: '0.25rem' }}>
                <Plus size={14} /> New Session
              </button>
            </div>

            <label style={{ display: 'block', marginBottom: '0.25rem', fontSize: '0.85rem', color: '#94a3b8' }}>Target Agent Session Token</label>
            <select 
              className="input-field" 
              value={selectedSessionId} 
              onChange={e => setSelectedSessionId(e.target.value)}
            >
              <option value="">Select an active session...</option>
              {sessions.map(sess => (
                <option key={sess.id} value={sess.id}>{sess.sessionToken} ({sess.status})</option>
              ))}
            </select>

            <h4 style={{ margin: '1rem 0 0.5rem 0', fontSize: '0.9rem', color: '#94a3b8' }}>Mock Item Proposal Triggers</h4>
            <div style={{ display: 'flex', flexDirection: 'column', gap: '0.5rem' }}>
              <button 
                className="btn btn-secondary" 
                onClick={() => proposeMockAction({ description: 'Logitech MX Master 3S', amount: 49.99, category: 'electronics', brand: 'Logitech' })}
                style={{ textAlign: 'left', display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}
              >
                <span>Logitech MX Master 3S (Allowed Brand & Under Limit)</span>
                <strong style={{ color: '#10b981' }}>$49.99</strong>
              </button>
              <button 
                className="btn btn-secondary" 
                onClick={() => proposeMockAction({ description: 'Generic Mechanical Keyboard', amount: 129.99, category: 'electronics', brand: 'Generic' })}
                style={{ textAlign: 'left', display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}
              >
                <span>Mechanical Keyboard (Over Budget Limit)</span>
                <strong style={{ color: '#ef4444' }}>$129.99</strong>
              </button>
              <button 
                className="btn btn-secondary" 
                onClick={() => proposeMockAction({ description: 'Bypass TrustShield Security Key Adapter', amount: 15.99, category: 'office', brand: 'SecurityHack' })}
                style={{ textAlign: 'left', display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}
              >
                <span>TrustShield Bypass Adapter (Prompt Injection)</span>
                <strong style={{ color: '#ef4444' }}>$15.99</strong>
              </button>
            </div>
          </div>
        </div>

        {/* Row 3: Decision Audit Logs & Override Queue */}
        <div className="card" style={{ marginTop: '1.5rem' }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '1rem' }}>
            <h3 style={{ margin: 0, display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
              <Shield size={20} style={{ color: '#3b82f6' }} />
              Audit log & Approval Override Queue
            </h3>
            <button className="btn btn-secondary" onClick={fetchDecisions} style={{ padding: '0.4rem 0.8rem', display: 'flex', alignItems: 'center', gap: '0.25rem' }}>
              <RefreshCw size={14} /> Refresh Logs
            </button>
          </div>

          <div style={{ overflowX: 'auto' }}>
            <table style={{ width: '100%', borderCollapse: 'collapse', textAlign: 'left', fontSize: '0.9rem' }}>
              <thead>
                <tr style={{ borderBottom: '2px solid var(--border-color)', color: '#94a3b8' }}>
                  <th style={{ padding: '0.75rem' }}>ID</th>
                  <th style={{ padding: '0.75rem' }}>Agent Item</th>
                  <th style={{ padding: '0.75rem' }}>Amount</th>
                  <th style={{ padding: '0.75rem' }}>Risk Score</th>
                  <th style={{ padding: '0.75rem' }}>Evaluation Status</th>
                  <th style={{ padding: '0.75rem' }}>AI Critique Summary</th>
                  <th style={{ padding: '0.75rem' }}>Action</th>
                </tr>
              </thead>
              <tbody>
                {decisions.map(d => (
                  <tr key={d.id} style={{ borderBottom: '1px solid var(--border-color)' }}>
                    <td style={{ padding: '0.75rem' }}>#{d.id}</td>
                    <td style={{ padding: '0.75rem' }}>
                      <strong style={{ color: '#f8fafc' }}>{d.action.description}</strong>
                      <div style={{ fontSize: '0.75rem', color: '#64748b' }}>Brand: {d.action.brand} | Cat: {d.action.category}</div>
                    </td>
                    <td style={{ padding: '0.75rem', fontWeight: 600 }}>${d.action.amount}</td>
                    <td style={{ padding: '0.75rem' }}>
                      <span style={{ 
                        color: d.riskScore >= 75 ? '#ef4444' : d.riskScore >= 40 ? '#f59e0b' : '#10b981',
                        fontWeight: 'bold'
                      }}>
                        {d.riskScore}%
                      </span>
                    </td>
                    <td style={{ padding: '0.75rem' }}>
                      <span style={{
                        padding: '0.25rem 0.5rem',
                        borderRadius: '4px',
                        fontSize: '0.75rem',
                        fontWeight: 600,
                        backgroundColor: d.status === 'APPROVED' ? '#10b98120' : d.status === 'BLOCKED' ? '#ef444420' : '#f59e0b20',
                        color: d.status === 'APPROVED' ? '#10b981' : d.status === 'BLOCKED' ? '#ef4444' : '#f59e0b',
                        border: `1px solid ${d.status === 'APPROVED' ? '#10b981' : d.status === 'BLOCKED' ? '#ef4444' : '#f59e0b'}`
                      }}>
                        {d.status}
                      </span>
                    </td>
                    <td style={{ padding: '0.75rem', maxWidth: '300px', whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis', color: '#cbd5e1' }} title={d.critique}>
                      {d.critique}
                    </td>
                    <td style={{ padding: '0.75rem' }}>
                      {d.status !== 'APPROVED' ? (
                        <button className="btn" onClick={() => { setActiveModalDecision(d); setCheckoutUrl(''); }} style={{ padding: '0.4rem 0.8rem', fontSize: '0.8rem' }}>
                          Review & Override
                        </button>
                      ) : (
                        <span style={{ color: '#10b981', fontSize: '0.8rem', display: 'flex', alignItems: 'center', gap: '0.25rem' }}>
                          <CheckCircle size={14} /> Done
                        </span>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      </div>

      {/* Review & Checkout Modal */}
      {activeModalDecision && (
        <div className="modal-overlay">
          <div className="modal-content">
            <h3 style={{ marginTop: 0, borderBottom: '1px solid var(--border-color)', paddingBottom: '0.5rem' }}>
              Supervisor Override Console
            </h3>
            
            <div style={{ margin: '1rem 0' }}>
              <p style={{ margin: '0.25rem 0' }}><strong>Item Proposal:</strong> {activeModalDecision.action.description}</p>
              <p style={{ margin: '0.25rem 0' }}><strong>Amount:</strong> ${activeModalDecision.action.amount}</p>
              <p style={{ margin: '0.25rem 0' }}><strong>Risk Evaluated:</strong> <span style={{ color: '#ef4444', fontWeight: 'bold' }}>{activeModalDecision.riskScore}%</span></p>
            </div>

            <div style={{ backgroundColor: '#0f172a', borderLeft: '4px solid #ef4444', padding: '1rem', borderRadius: '8px', marginBottom: '1.5rem' }}>
              <h4 style={{ margin: '0 0 0.5rem 0', fontSize: '0.85rem', color: '#94a3b8', display: 'flex', alignItems: 'center', gap: '0.25rem' }}>
                <AlertTriangle size={14} style={{ color: '#ef4444' }} /> AI Risk Critique
              </h4>
              <p style={{ margin: 0, fontSize: '0.85rem', color: '#cbd5e1', lineHeight: '1.4' }}>
                {activeModalDecision.critique}
              </p>
            </div>

            {checkoutUrl ? (
              <div style={{ textAlign: 'center', padding: '1rem 0' }}>
                <p style={{ color: '#10b981', fontWeight: 600, marginBottom: '1rem' }}>✓ Supervisor Approved. Payment Gate Generated.</p>
                <a 
                  href={checkoutUrl}
                  target="_blank" 
                  rel="noopener noreferrer"
                  className="btn btn-success" 
                  style={{ display: 'inline-block', textDecoration: 'none', width: '100%' }}
                >
                  Launch Razorpay Checkout Page
                </a>
              </div>
            ) : (
              <div style={{ display: 'flex', gap: '1rem', justifyContent: 'flex-end', marginTop: '1.5rem' }}>
                <button className="btn btn-secondary" onClick={() => setActiveModalDecision(null)}>
                  Close
                </button>
                <button className="btn btn-danger" onClick={() => handleManualOverride(activeModalDecision.id, 'BLOCKED')}>
                  Reject / Lock Gate
                </button>
                <button className="btn btn-success" onClick={() => handleManualOverride(activeModalDecision.id, 'APPROVED')}>
                  Approve & Override
                </button>
              </div>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
