import React from 'react';
import { Link } from 'react-router-dom';
import { ShieldAlert, ArrowLeft } from 'lucide-react';
import { useAuth } from '../context/authContextStore';

export const UnauthorizedPage: React.FC = () => {
  const { user } = useAuth();

  return (
    <section
      aria-labelledby="unauthorized-heading"
      style={{
        minHeight: '70vh',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        padding: '2rem 1rem',
      }}
    >
      <div
        style={{
          maxWidth: '460px',
          width: '100%',
          backgroundColor: 'var(--surface-card, #FFFFFF)',
          border: '1px solid var(--surface-divider, #E5E7EB)',
          borderRadius: 'var(--radius-lg, 12px)',
          padding: '2rem',
          textAlign: 'center',
          boxShadow: 'var(--shadow-sm, 0 1px 3px rgba(0,0,0,0.08))',
        }}
      >
        <div
          style={{
            width: '48px',
            height: '48px',
            borderRadius: '50%',
            backgroundColor: '#FEE2E2',
            color: '#B91C1C',
            display: 'inline-flex',
            alignItems: 'center',
            justifyContent: 'center',
            marginBottom: '1rem',
          }}
        >
          <ShieldAlert size={24} aria-hidden="true" />
        </div>
        <h1
          id="unauthorized-heading"
          style={{
            fontSize: '1.25rem',
            fontWeight: 700,
            color: 'var(--color-neutral-900, #18181B)',
            marginBottom: '0.5rem',
          }}
        >
          Access Restricted
        </h1>
        <p
          style={{
            fontSize: '0.875rem',
            color: 'var(--color-neutral-600, #52525B)',
            marginBottom: '1.5rem',
            lineHeight: 1.5,
          }}
        >
          {user
            ? `Your current role (${user.role}) does not have permission to view this page.`
            : 'You do not have permission to view this page.'}
        </p>
        <Link
          to="/"
          style={{
            display: 'inline-flex',
            alignItems: 'center',
            gap: '0.5rem',
            padding: '0.5rem 1rem',
            borderRadius: 'var(--radius-md, 6px)',
            backgroundColor: '#00B2DA',
            color: '#FFFFFF',
            fontSize: '0.875rem',
            fontWeight: 600,
            textDecoration: 'none',
          }}
        >
          <ArrowLeft size={16} aria-hidden="true" />
          Return to Home
        </Link>
      </div>
    </section>
  );
};
