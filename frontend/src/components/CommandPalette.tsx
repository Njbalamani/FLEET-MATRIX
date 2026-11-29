import { useEffect, useMemo, useRef, useState, type KeyboardEvent as ReactKeyboardEvent } from 'react';
import { useNavigate } from 'react-router-dom';
import { ArrowRight, CornerDownLeft, Search } from 'lucide-react';
import { useAuth } from '../auth/AuthContext';
import { navigation } from '../config/navigation';

interface CommandItem {
  to: string;
  label: string;
  group: string;
  icon: (typeof navigation)[number]['items'][number]['icon'];
  keywords: string[];
}

export function CommandPalette({ open, onClose }: { open: boolean; onClose: () => void }) {
  const [query, setQuery] = useState('');
  const [activeIndex, setActiveIndex] = useState(0);
  const inputRef = useRef<HTMLInputElement>(null);
  const { hasAnyRole } = useAuth();
  const navigate = useNavigate();

  const items = useMemo<CommandItem[]>(() => {
    const normalized = query.trim().toLowerCase();
    return navigation
      .flatMap((group) =>
        group.items
          .filter((item) => hasAnyRole(item.roles ?? []))
          .map((item) => ({
            to: item.to,
            label: item.label,
            group: group.label,
            icon: item.icon,
            keywords: [item.label, ...(item.keywords ?? [])]
          }))
      )
      .filter(
        (item) =>
          normalized === '' ||
          item.keywords.some((keyword) => keyword.toLowerCase().includes(normalized)) ||
          item.to.includes(normalized)
      );
  }, [hasAnyRole, query]);

  useEffect(() => {
    if (!open) {
      return;
    }
    setQuery('');
    setActiveIndex(0);
    const timer = window.setTimeout(() => inputRef.current?.focus(), 0);
    return () => window.clearTimeout(timer);
  }, [open]);

  useEffect(() => {
    setActiveIndex(0);
  }, [query]);

  if (!open) {
    return null;
  }

  function select(item: CommandItem): void {
    navigate(item.to);
    onClose();
  }

  function handleKeyDown(event: ReactKeyboardEvent<HTMLInputElement>): void {
    if (event.key === 'Escape') {
      onClose();
      return;
    }
    if (event.key === 'ArrowDown') {
      event.preventDefault();
      setActiveIndex((current) => (items.length === 0 ? 0 : (current + 1) % items.length));
      return;
    }
    if (event.key === 'ArrowUp') {
      event.preventDefault();
      setActiveIndex((current) => (items.length === 0 ? 0 : (current - 1 + items.length) % items.length));
      return;
    }
    if (event.key === 'Enter' && items[activeIndex]) {
      event.preventDefault();
      select(items[activeIndex]);
    }
  }

  return (
    <div className="command-overlay" onMouseDown={onClose}>
      <div
        className="command-dialog"
        role="dialog"
        aria-modal="true"
        aria-label="Command palette"
        onMouseDown={(event) => event.stopPropagation()}
      >
        <div className="command-input-row">
          <Search size={18} />
          <input
            ref={inputRef}
            value={query}
            onChange={(event) => setQuery(event.target.value)}
            onKeyDown={handleKeyDown}
            placeholder="Search pages, vehicles, invoices…"
            aria-label="Search commands"
          />
          <kbd>ESC</kbd>
        </div>

        <div className="command-results">
          {items.length === 0 ? (
            <div className="command-empty">No matching pages</div>
          ) : (
            items.map((item, index) => {
              const Icon = item.icon;
              return (
                <button
                  type="button"
                  key={item.to}
                  className={`command-result ${index === activeIndex ? 'command-result-active' : ''}`}
                  onMouseEnter={() => setActiveIndex(index)}
                  onClick={() => select(item)}
                >
                  <span className="command-result-icon">
                    <Icon size={17} />
                  </span>
                  <span className="command-result-copy">
                    <strong>{item.label}</strong>
                    <small>{item.group}</small>
                  </span>
                  {index === activeIndex ? <CornerDownLeft size={15} /> : <ArrowRight size={15} />}
                </button>
              );
            })
          )}
        </div>

        <div className="command-footer">
          <span><kbd>↑</kbd><kbd>↓</kbd> navigate</span>
          <span><kbd>↵</kbd> open</span>
          <span>FleetMatrix control tower</span>
        </div>
      </div>
    </div>
  );
}
