import React, { useRef, useState } from 'react'
import { createRoot } from 'react-dom/client'
import './style.css'

const example = { nodes: ['Web App', 'UI Kit', 'Auth', 'Core'], edges: [
  { dependency: 'Core', dependent: 'Auth' }, { dependency: 'Core', dependent: 'UI Kit' },
  { dependency: 'Auth', dependent: 'Web App' }, { dependency: 'UI Kit', dependent: 'Web App' }
] }

function App() {
  const [graph, setGraph] = useState(example)
  const [name, setName] = useState('')
  const [dependency, setDependency] = useState('')
  const [dependent, setDependent] = useState('')
  const [result, setResult] = useState(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)
  const [tab, setTab] = useState('workspace')
  const graphVersion = useRef(0)
  function update(next) { graphVersion.current++; setGraph(next); setResult(null); setError('') }
  function addNode(e) {
    e.preventDefault(); const value = name.trim()
    if (!value || value.length > 80 || graph.nodes.includes(value)) { setError('Use a unique name between 1 and 80 characters.'); return }
    if (graph.nodes.length >= 200) { setError('The maximum is 200 packages.'); return }
    update({ ...graph, nodes: [...graph.nodes, value] }); setName('')
  }
  function addEdge(e) {
    e.preventDefault()
    if (!dependency || !dependent) { setError('Choose both packages.'); return }
    if (graph.edges.some(edge => edge.dependency === dependency && edge.dependent === dependent)) { setError('That dependency already exists.'); return }
    if (graph.edges.length >= 2000) { setError('The maximum is 2,000 relationships.'); return }
    update({ ...graph, edges: [...graph.edges, { dependency, dependent }] })
  }
  async function resolve() {
    const requestVersion = graphVersion.current
    setLoading(true); setError(''); setResult(null)
    try {
      const response = await fetch('/api/graphs/resolve', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(graph) })
      const data = await response.json()
      if (!response.ok) throw new Error(data.message || 'Unable to resolve graph')
      if (requestVersion === graphVersion.current) setResult(data)
    } catch (err) { if (requestVersion === graphVersion.current) setError(err.message || 'Could not connect to the server.') }
    finally { setLoading(false) }
  }
  return <div className="shell">
    <aside><div className="brand"><span className="logo">◇</span><div>depgraph<small>DEPENDENCY RESOLVER</small></div></div>
      <div className="nav-label">WORKSPACE</div>
      <button className={'nav ' + (tab === 'workspace' ? 'active' : '')} onClick={() => setTab('workspace')}>▦ <span>Resolver</span></button>
      <button className={'nav ' + (tab === 'about' ? 'active' : '')} onClick={() => setTab('about')}>◉ <span>How it works</span></button>
      <div className="aside-bottom"><span className="status-dot"/> DSA PROJECT <small>Built for learning</small></div>
    </aside>
    <main><header><span>PROJECT / <strong>{tab === 'workspace' ? 'RESOLVER' : 'HOW IT WORKS'}</strong></span><span className="header-right">GRAPH THEORY <b>↗</b></span></header>
    {tab === 'about' ? <section className="intro"><div className="eyebrow">THE ALGORITHM</div><h1>From dependencies<br/><em>to direction.</em></h1><p>Each relationship points from a prerequisite to the package that needs it. Kahn’s algorithm repeatedly selects packages with no remaining prerequisites.</p><div className="about-card"><h2>What happens when there’s a cycle?</h2><p>If some packages can’t be processed, a depth-first search finds a concrete cycle. Break one relationship in that cycle and resolve again.</p><p>Both algorithms run in O(V + E) time and use O(V + E) space, where V is packages and E is relationships.</p></div><button className="primary" onClick={() => setTab('workspace')}>Open resolver →</button></section> : <>
      <section className="intro"><div className="eyebrow"><span/> GRAPH WORKSPACE</div><h1>Make dependencies<br/><em>make sense.</em></h1><p>Map the relationships between packages, find a valid installation order, and catch circular dependencies before they cause problems.</p></section>
      <div className="metrics"><div><span>PACKAGES</span><strong>{String(graph.nodes.length).padStart(2, '0')}</strong><small>Nodes in your graph</small></div><div><span>RELATIONSHIPS</span><strong>{String(graph.edges.length).padStart(2, '0')}</strong><small>Directed connections</small></div><div><span>GRAPH STATUS</span><strong className="metric-status">{result ? (result.hasCycle ? 'Cycle found' : 'Resolved') : 'Ready'}</strong><small>{result ? 'Analysis complete' : 'Waiting for analysis'}</small></div></div>
      <div className="workspace"><div className="left-col"><div className="section-heading"><div><div className="eyebrow">01 / BUILD YOUR GRAPH</div><h2>Packages & dependencies</h2><p>Add packages, then describe what depends on what.</p></div><button className="text-button" onClick={() => { update(example); setDependency(''); setDependent('') }}>↺ Load example</button></div>
      <div className="card"><div className="card-title"><div><span className="number">A</span><strong>Packages</strong></div><span className="count">{graph.nodes.length} TOTAL</span></div><form className="inline-form" onSubmit={addNode}><label className="sr-only" htmlFor="name">Package name</label><input id="name" value={name} onChange={e => setName(e.target.value)} placeholder="e.g. payment-service" maxLength="80"/><button className="secondary">+ Add package</button></form>
      <div className="chips">{graph.nodes.length === 0 && <p className="empty">No packages yet. Add one above.</p>}{graph.nodes.map(node => <span className="chip" key={node}><i/> {node}<button aria-label={'Remove ' + node} onClick={() => { update({ nodes: graph.nodes.filter(n => n !== node), edges: graph.edges.filter(e => e.dependency !== node && e.dependent !== node) }); if (dependency === node) setDependency(''); if (dependent === node) setDependent('') }}>×</button></span>)}</div></div>
      <div className="card"><div className="card-title"><div><span className="number">B</span><strong>Dependencies</strong></div><span className="count">{graph.edges.length} TOTAL</span></div><form onSubmit={addEdge}><div className="select-row"><label>PACKAGE<select value={dependent} onChange={e => setDependent(e.target.value)}><option value="">Select package</option>{graph.nodes.map(n => <option key={n}>{n}</option>)}</select></label><span className="depends">depends on →</span><label>PREREQUISITE<select value={dependency} onChange={e => setDependency(e.target.value)}><option value="">Select package</option>{graph.nodes.map(n => <option key={n}>{n}</option>)}</select></label></div><button className="secondary add-edge">+ Add relationship</button></form>
      <div className="edge-list">{graph.edges.length === 0 && <p className="empty">No relationships yet. Independent packages are valid too.</p>}{graph.edges.map((edge, i) => <div className="edge" key={JSON.stringify(edge)}><span><b>{edge.dependent}</b><small>depends on</small><b>{edge.dependency}</b></span><button aria-label={`Remove ${edge.dependent} depends on ${edge.dependency}`} onClick={() => update({ ...graph, edges: graph.edges.filter((_, index) => index !== i) })}>×</button></div>)}</div></div>
      {error && <div className="error" role="alert">{error}</div>}<div className="actions"><button className="primary" onClick={resolve} disabled={loading}>{loading ? 'Resolving…' : 'Resolve dependencies'} <span>→</span></button><button className="text-button" onClick={() => { update({ nodes: [], edges: [] }); setDependency(''); setDependent('') }}>Clear workspace</button></div></div>
      <div className="right-col"><div className="section-heading"><div><div className="eyebrow">02 / ANALYZE</div><h2>Resolution output</h2><p>Your results will appear here.</p></div></div><div className="output"><div className="output-head"><span>◈ &nbsp; RESOLUTION</span><span className="output-dot">●</span></div>{!result ? <div className="output-empty"><div className="orbit">◇</div><h3>Ready when you are.</h3><p>Build your graph and run the resolver to see your installation order.</p></div> : result.hasCycle ? <div className="output-result"><div className="result-label danger">● CIRCULAR DEPENDENCY</div><h3>We found a cycle.</h3><p>Remove one of these relationships to continue.</p><div className="cycle">{result.cycle.join(' → ')}</div></div> : <div className="output-result"><div className="result-label">● RESOLVED SUCCESSFULLY</div><h3>Installation order</h3><p>Install each package after the ones above it.</p><ol>{result.order.map(n => <li key={n}>{n}</li>)}</ol>{result.order.length === 0 && <p>Your graph is empty.</p>}</div>}<div className="output-foot">KAHN’S ALGORITHM <span>O(V + E)</span></div></div><div className="tip"><span>✳</span><p><strong>QUICK TIP</strong> A dependency is installed before the package that needs it. Cycles mean no valid order exists.</p></div></div></div>
      <footer><span>DEPGRAPH © 2026</span><span>MADE FOR CURIOUS MINDS ↗</span></footer></>}
    </main></div>
}

createRoot(document.getElementById('root')).render(<App />)
