import { useEffect, useMemo, useState, type ReactNode } from 'react';
import { ArrowDown, ArrowUp, ArrowUpDown, ChevronLeft, ChevronRight, Download } from 'lucide-react';
import { EmptyState } from './ui';

export interface DataTableColumn<T> {
  key: string;
  header: string;
  render: (row: T) => ReactNode;
  sortValue?: (row: T) => string | number | undefined | null;
  width?: string;
  align?: 'left' | 'right' | 'center';
}

interface SortState {
  key: string;
  direction: 'asc' | 'desc';
}

function compareValues(left: unknown, right: unknown): number {
  if (left === right) {
    return 0;
  }
  if (left === undefined || left === null || left === '') {
    return 1;
  }
  if (right === undefined || right === null || right === '') {
    return -1;
  }
  if (typeof left === 'number' && typeof right === 'number') {
    return left - right;
  }
  return String(left).localeCompare(String(right));
}

function exportCell(value: unknown): string {
  if (value === undefined || value === null) {
    return '';
  }
  return `"${String(value).replace(/"/g, '""')}"`;
}

export function DataTable<T>({
  columns,
  rows,
  rowKey,
  onRowClick,
  selectedKey,
  pageSize = 0,
  exportName,
  emptyTitle = 'Nothing to show',
  emptyDescription
}: {
  columns: Array<DataTableColumn<T>>;
  rows: T[];
  rowKey: (row: T, index: number) => string;
  onRowClick?: (row: T) => void;
  selectedKey?: string;
  pageSize?: number;
  exportName?: string;
  emptyTitle?: string;
  emptyDescription?: string;
}) {
  const [sort, setSort] = useState<SortState | null>(null);
  const [page, setPage] = useState(0);

  useEffect(() => {
    setPage(0);
  }, [rows.length, pageSize]);

  const sortedRows = useMemo(() => {
    if (!sort) {
      return rows;
    }
    const column = columns.find((item) => item.key === sort.key);
    if (!column?.sortValue) {
      return rows;
    }
    const direction = sort.direction === 'asc' ? 1 : -1;
    return [...rows].sort((left, right) => direction * compareValues(column.sortValue?.(left), column.sortValue?.(right)));
  }, [columns, rows, sort]);

  const totalPages = pageSize > 0 ? Math.max(1, Math.ceil(sortedRows.length / pageSize)) : 1;
  const currentPage = Math.min(page, totalPages - 1);
  const visibleRows = pageSize > 0 ? sortedRows.slice(currentPage * pageSize, (currentPage + 1) * pageSize) : sortedRows;

  function toggleSort(column: DataTableColumn<T>): void {
    if (!column.sortValue) {
      return;
    }
    setSort((current) => {
      if (current?.key !== column.key) {
        return { key: column.key, direction: 'asc' };
      }
      if (current.direction === 'asc') {
        return { key: column.key, direction: 'desc' };
      }
      return null;
    });
  }

  function exportCsv(): void {
    const csvRows = [
      columns.map((column) => exportCell(column.header)).join(','),
      ...sortedRows.map((row) =>
        columns
          .map((column) => {
            const value =
              column.sortValue?.(row) ?? (row as Record<string, unknown>)[column.key] ?? '';
            return exportCell(value);
          })
          .join(',')
      )
    ];
    const blob = new Blob([csvRows.join('\n')], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = `${exportName ?? 'export'}.csv`;
    document.body.appendChild(link);
    link.click();
    link.remove();
    URL.revokeObjectURL(url);
  }

  if (rows.length === 0) {
    return <EmptyState title={emptyTitle} description={emptyDescription} />;
  }

  return (
    <div className="data-table-wrap">
      {exportName ? (
        <div className="table-toolbar">
          <span>{sortedRows.length} records</span>
          <button type="button" className="small-button" onClick={exportCsv}>
            <Download size={14} /> Export CSV
          </button>
        </div>
      ) : null}
      <div className="table-scroll">
        <table className="data-table">
          <thead>
            <tr>
              {columns.map((column) => (
                <th
                  key={column.key}
                  style={{ width: column.width, textAlign: column.align ?? 'left' }}
                  scope="col"
                >
                  {column.sortValue ? (
                    <button type="button" className="table-sort" onClick={() => toggleSort(column)}>
                      {column.header}
                      {sort?.key === column.key ? (
                        sort.direction === 'asc' ? <ArrowUp size={12} /> : <ArrowDown size={12} />
                      ) : (
                        <ArrowUpDown size={12} />
                      )}
                    </button>
                  ) : (
                    column.header
                  )}
                </th>
              ))}
            </tr>
          </thead>
          <tbody>
            {visibleRows.map((row, index) => {
              const key = rowKey(row, index);
              return (
                <tr
                  key={key}
                  className={onRowClick ? 'clickable-row' : undefined}
                  data-selected={selectedKey === key ? 'true' : undefined}
                  onClick={onRowClick ? () => onRowClick(row) : undefined}
                >
                  {columns.map((column) => (
                    <td key={column.key} style={{ textAlign: column.align ?? 'left' }}>
                      {column.render(row)}
                    </td>
                  ))}
                </tr>
              );
            })}
          </tbody>
        </table>
      </div>
      {pageSize > 0 && totalPages > 1 ? (
        <div className="table-pagination">
          <button
            type="button"
            className="small-button"
            disabled={currentPage === 0}
            onClick={() => setPage((value) => Math.max(0, value - 1))}
          >
            <ChevronLeft size={14} /> Previous
          </button>
          <span>
            Page {currentPage + 1} of {totalPages}
          </span>
          <button
            type="button"
            className="small-button"
            disabled={currentPage + 1 >= totalPages}
            onClick={() => setPage((value) => Math.min(totalPages - 1, value + 1))}
          >
            Next <ChevronRight size={14} />
          </button>
        </div>
      ) : null}
    </div>
  );
}
