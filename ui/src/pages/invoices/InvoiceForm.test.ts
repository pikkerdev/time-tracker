import {fireEvent, render} from '@testing-library/svelte'
import InvoiceForm from './InvoiceForm.svelte'
import {t} from 'i18n'
import api from 'src/api/api'
import {debi} from 'src/stores/debi'
import type {DebiConnection} from 'src/api/types'

it('shows fixed price option when creating an invoice', async () => {
  const {container} = render(InvoiceForm, {selectedEntryIds: ['1', '2']})
  const checkbox = container.querySelector('input[type=checkbox]') as HTMLInputElement

  expect(checkbox).to.not.be.null
  expect(checkbox.checked).to.be.false

  await fireEvent.click(checkbox)

  expect(checkbox.checked).to.be.true
  expect(container.textContent).to.contain(t.invoices.fixedPriceHelp)
})

it('creates the invoice in Debi when it is turned on', async () => {
  debi.set({url: 'https://debi.ee', companyId: '3g', enabled: true} as DebiConnection)
  const post = vi.spyOn(api, 'post').mockResolvedValue({debiId: '5h', debiNumber: '20260601000'})
  const onSaved = vi.fn()
  const {container} = render(InvoiceForm, {selectedEntryIds: ['1'], onSaved})
  expect(container.textContent).not.to.contain(t.invoices.invoiceTitle)

  await fireEvent.submit(container.querySelector('form')!)

  await vi.waitFor(() => expect(container.querySelector('a')!.href).to.equal('https://debi.ee/sales-invoices/5h?company=3g'))
  expect(container.textContent).to.contain('20260601000')
  expect(post.mock.calls[0][1]).to.have.property('debiKey').that.is.a('string')
  expect(onSaved).toHaveBeenCalled()
  debi.set(undefined)
})
