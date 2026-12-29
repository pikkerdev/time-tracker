import {fireEvent, render} from '@testing-library/svelte'
import InvoiceRowField from './InvoiceRowField.svelte'
import {t} from 'i18n'
import {InvoiceRowType} from 'src/api/types'

it('marks a custom row as vat free', async () => {
  const rows = [{description: 'Late fee', amount: 10, type: InvoiceRowType.CUSTOM, vatFree: false}]
  const {container} = render(InvoiceRowField, {rows})
  const checkbox = container.querySelector(`input[title="${t.invoices.vatFree}"]`) as HTMLInputElement
  expect(checkbox.checked).to.be.false

  await fireEvent.click(checkbox)

  expect(rows[0].vatFree).to.be.true
})

it('does not allow changing time entry rows', () => {
  const rows = [{description: 'DEVELOPER', amount: 10, hours: 1, rate: 10, type: InvoiceRowType.TIMEENTRY, vatFree: false}]
  const {container} = render(InvoiceRowField, {rows})
  expect((container.querySelector('input[type=checkbox]') as HTMLInputElement).disabled).to.be.true
})
