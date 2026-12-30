import {render} from '@testing-library/svelte'
import TimeEntryTable from './TimeEntryTable.svelte'
import {t} from 'i18n'
import {user} from 'src/stores/auth'
import {debi} from 'src/stores/debi'
import {type DebiConnection, InvoiceDebiState, InvoiceStatus, ProjectMemberRole, type TimeEntryView, type User} from 'src/api/types'

const entry: TimeEntryView = {customerName: 'Acme', projectName: 'Alpha', userName: 'Jane', invoice: {number: '20261102000', status: InvoiceStatus.CREATED, debiId: '5h', debiState: InvoiceDebiState.CREATED},
  entry: {id: '1', projectId: '2', userId: '3', invoiceId: 2026110201, date: '2026-11-02', hours: 1, hourlyRate: 50, activity: 'Development', role: ProjectMemberRole.DEVELOPER, storyIds: []}}

describe('TimeEntryTable', () => {
  beforeEach(() => user.set({isAdmin: true} as User))
  afterEach(() => debi.set(undefined))

  function badge(timeEntry: TimeEntryView) {
    const link = render(TimeEntryTable, {timeEntries: [timeEntry]}).container.querySelector<HTMLAnchorElement>('td a')!
    return [link.textContent!.trim().replace(/\s+/g, ' '), link.getAttribute('href')]
  }

  it('links to the invoice in Debi with its status', () => {
    debi.set({url: 'https://debi.ee', companyId: '3g'} as DebiConnection)
    expect(badge(entry)).to.deep.equal([`${t.debi.states.created} #20261102000`, 'https://debi.ee/sales-invoices/5h?company=3g'])
  })

  it.each([[InvoiceStatus.SENT, t.invoices.sent], [InvoiceStatus.PAID, t.invoices.paid]])('shows that the invoice in Debi is %s', (status, label) => {
    expect(badge({...entry, invoice: {...entry.invoice!, status}})[0]).to.equal(`${label} #20261102000`)
  })

  it('shows a credited invoice', () => {
    expect(badge({...entry, invoice: {...entry.invoice!, status: InvoiceStatus.PAID, debiState: InvoiceDebiState.KEPT}})[0]).to.equal(`${t.debi.states.credited} #20261102000`)
  })

  it('does not link to an invoice that is not in Debi yet', () => {
    expect(badge({...entry, invoice: {status: InvoiceStatus.CREATED, debiState: InvoiceDebiState.QUEUED}})).to.deep.equal([t.debi.states.queued, null])
  })

  it('links to own invoice', () => {
    const invoice = {number: '2026110201', status: InvoiceStatus.SENT}
    expect(badge({...entry, invoice})).to.deep.equal([`${t.invoices.sent} #2026110201`, '/invoices/2026110201'])
  })
})
