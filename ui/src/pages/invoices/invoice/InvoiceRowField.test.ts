import {fireEvent, render} from '@testing-library/svelte'
import InvoiceRowField from './InvoiceRowField.svelte'
import {t} from 'i18n'
import {InvoiceRowType} from 'src/api/types'

it('marks a custom row as a late fee', async () => {
  const rows = [{description: 'Late fee', amount: 10, type: InvoiceRowType.CUSTOM}]
  const {container} = render(InvoiceRowField, {rows})
  const checkbox = container.querySelector(`input[title="${t.invoices.lateFee}"]`) as HTMLInputElement
  expect(checkbox.checked).to.be.false

  await fireEvent.click(checkbox)

  expect(rows[0].type).to.equal(InvoiceRowType.LATE_FEE)

  await fireEvent.click(checkbox)

  expect(rows[0].type).to.equal(InvoiceRowType.CUSTOM)
})

it('does not allow changing time entry rows', () => {
  const rows = [{description: 'DEVELOPER', amount: 10, hours: 1, rate: 10, type: InvoiceRowType.TIMEENTRY}]
  const {container} = render(InvoiceRowField, {rows})
  expect((container.querySelector('input[type=checkbox]') as HTMLInputElement).disabled).to.be.true
})
