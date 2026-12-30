import {fireEvent, render} from '@testing-library/svelte'
import InvoiceForm from './InvoiceForm.svelte'
import {t} from 'i18n'
import api from 'src/api/api'
import {debi} from 'src/stores/debi'
import {toastStore} from 'src/stores/toasts'
import {get} from 'svelte/store'
import {type DebiConnection, type Invoice, type InvoiceCreateRequest, InvoiceDebiState} from 'src/api/types'

it('shows fixed price option when creating an invoice', async () => {
  const {container} = render(InvoiceForm, {selectedEntryIds: ['1', '2']})
  const checkbox = container.querySelector('input[type=checkbox]') as HTMLInputElement

  expect(checkbox).to.not.be.null
  expect(checkbox.checked).to.be.false

  await fireEvent.click(checkbox)

  expect(checkbox.checked).to.be.true
  expect(container.textContent).to.contain(t.invoices.fixedPriceHelp)
})

describe('when Debi is turned on', () => {
  beforeEach(() => debi.set({url: 'https://debi.ee', companyId: '3g', enabled: true} as DebiConnection))
  afterEach(() => {
    debi.set(undefined)
    toastStore.set([])
    vi.restoreAllMocks()
  })

  async function create(response: Partial<Invoice>, fixedPrice = false) {
    const post = vi.spyOn(api, 'post').mockResolvedValue(response)
    const onSaved = vi.fn()
    const {container} = render(InvoiceForm, {selectedEntryIds: ['1'], onSaved})
    if (fixedPrice) await fireEvent.click(container.querySelector('input[type=checkbox]')!)
    await fireEvent.submit(container.querySelector('form')!)
    await vi.waitFor(() => expect(onSaved).toHaveBeenCalled())
    return {container, request: post.mock.calls[0][1] as InvoiceCreateRequest}
  }

  it('hides title and custom rows', () => {
    const {container} = render(InvoiceForm, {selectedEntryIds: ['1']})
    expect(container.textContent).not.to.contain(t.invoices.invoiceTitle)
    expect(container.querySelector('.invoice-rows')).to.be.null
  })

  it('links to the created invoice', async () => {
    const {container} = await create({debiState: InvoiceDebiState.CREATED, debiId: '5h', debiNumber: '20260601000'})
    await vi.waitFor(() => expect(container.querySelector('a')!.href).to.equal('https://debi.ee/sales-invoices/5h?company=3g'))
    expect(container.textContent).to.contain('20260601000')
  })

  it('sends fixed price hours without an amount', async () => {
    const {container, request} = await create({debiState: InvoiceDebiState.CREATED, debiId: '5h'}, true)
    expect(request).to.include({fixedPrice: true})
    expect(request.rows).to.deep.equal([])
    expect(container.querySelector('form')).to.be.null
  })

  it('tells when the invoice waits in the queue or was refused', async () => {
    await create({debiState: InvoiceDebiState.QUEUED})
    await vi.waitFor(() => expect(JSON.stringify(get(toastStore))).to.contain(t.debi.queuedHelp))
    await create({debiState: InvoiceDebiState.REFUSED, debiError: 'Debi: Period is locked'})
    await vi.waitFor(() => expect(JSON.stringify(get(toastStore))).to.contain('Period is locked'))
  })
})
