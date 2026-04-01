import React, { useState, useEffect } from 'react';
import api from '../../services/api';

const QuotationsPage: React.FC = () => {
  const [quotes, setQuotes] = useState<any[]>([]);
  const [loading, setLoading] = useState(true);

  const fetchQuotes = async () => {
    try {
      setLoading(true);
      const res = await api.get('/api/quotations');
      setQuotes(res.data);
    } catch (err) {
      console.error("Failed to fetch quotes", err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchQuotes();
  }, []);

  return (
    <div className="fade-in">
      <header style={{ marginBottom: '2rem', display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
        <div>
          <h1 style={{ margin: 0, fontSize: '1.5rem' }}>Quotations</h1>
          <p style={{ color: 'var(--text-muted)', margin: 0 }}>Create and track pricing packages for clients.</p>
        </div>
        <button className="btn-primary" onClick={() => {/* Open Modal */}}>+ New Quote</button>
      </header>

      <div className="card" style={{ padding: 0, overflow: 'hidden' }}>
        <table style={{ width: '100%', borderCollapse: 'collapse', textAlign: 'left' }}>
          <thead>
            <tr style={{ background: 'var(--bg-input)', color: 'var(--text-muted)', fontSize: '0.8rem', textTransform: 'uppercase' }}>
              <th style={{ padding: '1rem 1.5rem' }}>Client</th>
              <th style={{ padding: '1rem 1.5rem' }}>Service</th>
              <th style={{ padding: '1rem 1.5rem' }}>Amount</th>
              <th style={{ padding: '1rem 1.5rem' }}>Status</th>
              <th style={{ padding: '1rem 1.5rem' }}>Actions</th>
            </tr>
          </thead>
          <tbody>
            {quotes.map(q => (
              <tr key={q.id} style={{ borderBottom: '1px solid var(--border-subtle)' }}>
                <td style={{ padding: '1.25rem 1.5rem', fontWeight: 600 }}>{q.clientName}</td>
                <td style={{ padding: '1.25rem 1.5rem' }}>{q.serviceType}</td>
                <td style={{ padding: '1.25rem 1.5rem', color: 'var(--accent-primary)', fontWeight: 700 }}>{q.currency} {q.totalAmount}</td>
                <td style={{ padding: '1.25rem 1.5rem' }}>
                  <span style={{ 
                    padding: '4px 8px', 
                    borderRadius: '4px', 
                    fontSize: '0.75rem', 
                    fontWeight: 700,
                    background: q.status === 'ACCEPTED' ? 'rgba(16, 185, 129, 0.1)' : 'rgba(245, 158, 11, 0.1)',
                    color: q.status === 'ACCEPTED' ? '#10b981' : '#f59e0b'
                  }}>
                    {q.status}
                  </span>
                </td>
                <td style={{ padding: '1.25rem 1.5rem' }}>
                  <button className="btn-secondary" style={{ padding: '4px 12px', fontSize: '0.8rem' }}>View</button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
        {!loading && quotes.length === 0 && (
          <div style={{ padding: '4rem', textAlign: 'center', color: 'var(--text-muted)' }}>
            <p>No quotations found. Create your first pricing package above.</p>
          </div>
        )}
      </div>
    </div>
  );
};

export default QuotationsPage;
