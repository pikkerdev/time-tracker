import {fireEvent, render} from '@testing-library/svelte'
import DebiNotices from './DebiNotices.svelte'
import api from 'src/api/api'
import {t} from 'i18n'
import {type Invoice, InvoiceDebiState, type InvoiceView} from 'src/api/types'

const view = (invoice: Partial<Invoice>) => ({invoice: {id: 2026060102, date: '2026-06-01', ...invoice}, customerName: 'Acme', projectName: 'Alpha'}) as InvoiceView

describe('DebiNotices', () => {
  afterEach(() => vi.restoreAllMocks())

  async function show(invoice: Partial<Invoice>) {
    vi.spyOn(api, 'get').mockResolvedValueOnce([view(invoice)]).mockResolvedValue([])
    const onChanged = vi.fn()
    const {container, findByText, getByRole} = render(DebiNotices, {onChanged})
    await findByText(/Acme · Alpha/)
    const click = async (name: string) => {
      await fireEvent.click(getByRole('button', {name}))
      await vi.waitFor(() => expect(onChanged).toHaveBeenCalled())
      expect(container.querySelector('li')).to.be.null
    }
    return {container, click}
  }

  it('is empty when nothing needs attention', async () => {
    const get = vi.spyOn(api, 'get').mockResolvedValue([])
    const {container} = render(DebiNotices)
    await vi.waitFor(() => expect(get).toHaveBeenCalledWith('debi/invoices'))
    expect(container.textContent!.trim()).to.equal('')
  })

  it('shows why Debi refused the invoice and sends it again', async () => {
    const post = vi.spyOn(api, 'post').mockResolvedValue({debiState: InvoiceDebiState.CREATED, debiNumber: 'A-1'})
    const {container, click} = await show({debiState: InvoiceDebiState.REFUSED, debiError: 'Debi: Period is locked'})
    expect(container.textContent).to.contain('Debi: Period is locked')
    await click(t.debi.sendAgain)
    expect(post).toHaveBeenCalledWith('debi/invoices/2026060102/send')
  })

  it('cancels a queued invoice', async () => {
    vi.spyOn(window, 'confirm').mockReturnValue(true)
    const del = vi.spyOn(api, 'delete').mockResolvedValue(null)
    const {container, click} = await show({debiState: InvoiceDebiState.QUEUED})
    expect(container.textContent).to.contain(t.debi.queuedHelp)
    await click(t.debi.cancelInvoice)
    expect(del).toHaveBeenCalledWith('debi/invoices/2026060102')
  })

  it.each([[t.debi.billAgain, 'true'], [t.debi.keepBilled, 'false']])('asks about a credited invoice: %s', async (label, answer) => {
    const post = vi.spyOn(api, 'post').mockResolvedValue(null)
    const {container, click} = await show({debiState: InvoiceDebiState.CREDITED, debiNumber: 'A-1'})
    expect(container.textContent).to.contain('#A-1').and.to.contain(t.debi.billAgainQuestion)
    await click(label)
    expect(post).toHaveBeenCalledWith('debi/invoices/2026060102/credited', answer)
  })
})
