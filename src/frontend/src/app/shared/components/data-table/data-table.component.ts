import { Component, EventEmitter, Input, Output } from '@angular/core';

export interface TableColumn {
  key: string;
  label: string;
  truncate?: number;
  /** When true, wraps value in <span class="badge badge--{value}"> */
  badge?: boolean;
  /** When true, clicking the column header emits sortChange */
  sortable?: boolean;
}

export interface TableAction {
  label: string;
  cssClass?: string; // e.g. 'btn--primary', 'btn--danger' — defaults to 'btn--ghost'
}

@Component({
  selector: 'app-data-table',
  standalone: true,
  imports: [],
  template: `
    <div class="table-wrap">
      <table>
        <thead>
          <tr>
            @for (col of columns; track col.key) {
              <th
                [style.cursor]="col.sortable ? 'pointer' : ''"
                [style.user-select]="col.sortable ? 'none' : ''"
                (click)="col.sortable && onSortClick(col.key)"
              >
                {{ col.label }}
                @if (col.sortable && sortField === col.key) {
                  <span style="margin-left:.3rem;font-size:.75rem;">{{ sortDir === 'asc' ? '▲' : '▼' }}</span>
                } @else if (col.sortable) {
                  <span style="margin-left:.3rem;font-size:.75rem;opacity:.3;">⇅</span>
                }
              </th>
            }
            @if (actions.length > 0) { <th>Actions</th> }
          </tr>
        </thead>
        <tbody>
          @if (loading) {
            <tr>
              <td [attr.colspan]="columns.length + (actions.length > 0 ? 1 : 0)"
                  style="text-align:center;padding:2rem;color:var(--text-muted);">Loading…</td>
            </tr>
          } @else if (rows.length === 0) {
            <tr>
              <td [attr.colspan]="columns.length + (actions.length > 0 ? 1 : 0)"
                  style="text-align:center;padding:2rem;color:var(--text-muted);">No results.</td>
            </tr>
          } @else {
            @for (row of rows; track $index) {
              <tr [class.clickable-row]="rowClickable" (click)="onRowClick(row)">
                @for (col of columns; track col.key) {
                  <td>
                    @if (col.badge) {
                      <span [class]="'badge badge--' + getCellText(row, col)">{{ getCellText(row, col) }}</span>
                    } @else {
                      {{ getCellText(row, col) }}
                    }
                  </td>
                }
                @if (actions.length > 0) {
                  <td class="table-actions-cell">
                    @for (action of actions; track action.label) {
                      <button
                        [class]="'btn btn--sm ' + (action.cssClass || 'btn--ghost')"
                        (click)="$event.stopPropagation(); actionClick.emit({ action, row })"
                      >{{ action.label }}</button>
                    }
                  </td>
                }
              </tr>
            }
          }
        </tbody>
      </table>
    </div>
  `,
})
export class DataTableComponent {
  @Input() columns: TableColumn[] = [];
  @Input() rows: any[] = [];
  @Input() loading = false;
  @Input() actions: TableAction[] = [];
  @Input() rowClickable = false;
  @Input() sortField = '';
  @Input() sortDir: 'asc' | 'desc' = 'asc';

  @Output() rowClick = new EventEmitter<any>();
  @Output() actionClick = new EventEmitter<{ action: TableAction; row: any }>();
  @Output() sortChange = new EventEmitter<{ field: string; dir: 'asc' | 'desc' }>();

  onRowClick(row: any): void {
    if (this.rowClickable) this.rowClick.emit(row);
  }

  onSortClick(field: string): void {
    const dir = this.sortField === field && this.sortDir === 'asc' ? 'desc' : 'asc';
    this.sortChange.emit({ field, dir });
  }

  getCellText(row: any, col: TableColumn): string {
    const val = col.key.split('.').reduce((obj: any, k: string) => obj?.[k], row);
    const str = val != null ? String(val) : '';
    if (col.truncate && str.length > col.truncate) return str.slice(0, col.truncate) + '…';
    return str;
  }
}
