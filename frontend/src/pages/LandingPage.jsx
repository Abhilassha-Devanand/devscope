import { Link } from 'react-router-dom';
import {
  ArrowRight,
  Bot,
  Briefcase,
  Code2,
  FileSearch,
  GitBranch,
  Layers,
  Map,
  ShieldCheck,
  Sparkles,
  Users,
} from 'lucide-react';
import BrandLogo from '../components/common/BrandLogo';
import ThemeToggle from '../components/common/ThemeToggle';

const MODULES = [
  {
    icon: GitBranch,
    phase: 'Phase 2',
    title: 'GitHub Intelligence',
    desc: 'OAuth-connected repository analytics, tech-stack detection, PRs, issues, and architecture signals.',
  },
  {
    icon: Code2,
    phase: 'Phase 3',
    title: 'Coding Platforms',
    desc: 'Unified LeetCode & Codeforces statistics with explicit availability tracking — zero fabricated numbers.',
  },
  {
    icon: Sparkles,
    phase: 'Phase 4',
    title: 'AI Skill Gap Analyzer',
    desc: 'Evidence-based proficiency reports separating demonstrated skills from self-reported claims.',
  },
  {
    icon: Users,
    phase: 'Phase 5',
    title: 'Developer Comparison',
    desc: 'Compare language breadth, DSA readiness, and role alignment with public profiles via radar charts.',
  },
  {
    icon: FileSearch,
    phase: 'Phase 6',
    title: 'Job Description Analyzer',
    desc: 'Paste any JD to extract requirements, inspect honest match gaps, and trigger targeted prep plans.',
  },
  {
    icon: Map,
    phase: 'Phase 7',
    title: 'AI Roadmaps & Assistant',
    desc: 'Personalized weekly roadmaps, task tracking, and a profile-aware AI career coach.',
  },
];

export default function LandingPage() {
  return (
    <div className="min-h-screen bg-canvas text-ink">
      {/* Navbar */}
      <header className="sticky top-0 z-30 border-b border-line bg-canvas/85 backdrop-blur-md">
        <div className="mx-auto flex h-16 max-w-6xl items-center justify-between px-4 sm:px-6">
          <Link to="/">
            <BrandLogo />
          </Link>
          <div className="flex items-center gap-3">
            <ThemeToggle />
            <Link to="/login" className="hidden text-sm font-medium text-ink-secondary transition hover:text-ink sm:inline-block">
              Sign in
            </Link>
            <Link to="/register" className="ds-btn-primary py-2 text-xs sm:text-sm">
              Get started
              <ArrowRight className="h-3.5 w-3.5" />
            </Link>
          </div>
        </div>
      </header>

      {/* Hero */}
      <section className="relative overflow-hidden border-b border-line">
        <div className="pointer-events-none absolute inset-0 bg-[radial-gradient(ellipse_at_top,rgba(99,102,241,0.14),transparent_55%)]" />
        <div className="relative mx-auto max-w-6xl px-4 py-20 sm:px-6 lg:py-28">
          <div className="mx-auto max-w-3xl text-center">
            <div className="mb-6 inline-flex items-center gap-2 rounded-full border border-line bg-surface px-3 py-1 text-xs text-ink-secondary">
              <span className="h-1.5 w-1.5 rounded-full bg-emerald-500" />
              <span>Phase 1 Live — Auth, Profile, MySQL 8 Schema & FastAPI AI Core</span>
            </div>

            <h1 className="text-4xl font-semibold tracking-tight text-ink sm:text-5xl lg:text-6xl">
              Developer intelligence built on{' '}
              <span className="bg-gradient-to-r from-indigo-400 to-cyan-400 bg-clip-text text-transparent">
                real evidence
              </span>
            </h1>

            <p className="mx-auto mt-6 max-w-2xl text-base leading-relaxed text-ink-secondary sm:text-lg">
              DevScope consolidates your GitHub engineering work, competitive programming stats,
              and self-confirmed skills into an honest career intelligence platform powered by
              Spring Boot, React, MySQL 8, and FastAPI.
            </p>

            <div className="mt-9 flex flex-col items-center justify-center gap-3 sm:flex-row">
              <Link to="/register" className="ds-btn-primary w-full px-6 py-3 sm:w-auto">
                Create developer account
                <ArrowRight className="h-4 w-4" />
              </Link>
              <Link to="/login" className="ds-btn-secondary w-full px-6 py-3 sm:w-auto">
                Sign in to workspace
              </Link>
            </div>
          </div>

          {/* Architecture strip */}
          <div className="mx-auto mt-16 grid max-w-4xl grid-cols-1 gap-4 sm:grid-cols-3">
            {[
              { icon: Layers, label: 'React + Vite + Tailwind', sub: 'Frontend SPA (:5173)' },
              { icon: ShieldCheck, label: 'Spring Boot 3 + MySQL 8', sub: 'JWT Auth & Core API (:8080)' },
              { icon: Bot, label: 'Python FastAPI + Pydantic', sub: 'Independent AI Service (:8001)' },
            ].map((item) => {
              const Icon = item.icon;
              return (
                <div key={item.label} className="ds-card flex items-center gap-3.5 p-4">
                  <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-lg bg-accent-soft text-accent">
                    <Icon className="h-5 w-5" />
                  </div>
                  <div>
                    <div className="text-sm font-medium text-ink">{item.label}</div>
                    <div className="font-mono text-[11px] text-ink-muted">{item.sub}</div>
                  </div>
                </div>
              );
            })}
          </div>
        </div>
      </section>

      {/* Modules */}
      <section className="mx-auto max-w-6xl px-4 py-20 sm:px-6">
        <div className="mb-12 flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
          <div>
            <p className="font-mono text-xs font-medium uppercase tracking-wider text-accent">
              Platform Roadmap
            </p>
            <h2 className="mt-2 text-2xl font-semibold tracking-tight text-ink sm:text-3xl">
              Nine integrated modules, shipped systematically
            </h2>
          </div>
          <div className="flex items-center gap-2 text-xs text-ink-muted">
            <Briefcase className="h-3.5 w-3.5" />
            <span>Zero fake statistics — missing data is always labeled honestly.</span>
          </div>
        </div>

        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {MODULES.map((m) => {
            const Icon = m.icon;
            return (
              <div key={m.title} className="ds-card p-6 transition hover:border-line-strong">
                <div className="mb-4 flex items-center justify-between">
                  <div className="flex h-9 w-9 items-center justify-center rounded-lg border border-line bg-elevated text-ink">
                    <Icon className="h-4 w-4" />
                  </div>
                  <span className="rounded-full border border-line bg-elevated px-2.5 py-0.5 font-mono text-[10px] font-medium text-ink-muted">
                    {m.phase}
                  </span>
                </div>
                <h3 className="text-base font-medium text-ink">{m.title}</h3>
                <p className="mt-2 text-sm leading-relaxed text-ink-secondary">{m.desc}</p>
              </div>
            );
          })}
        </div>
      </section>

      {/* Footer */}
      <footer className="border-t border-line py-8">
        <div className="mx-auto flex max-w-6xl flex-col items-center justify-between gap-4 px-4 text-xs text-ink-muted sm:flex-row sm:px-6">
          <BrandLogo size="sm" />
          <p>DevScope — Independent React, Spring Boot, FastAPI & MySQL 8 Platform.</p>
        </div>
      </footer>
    </div>
  );
}
