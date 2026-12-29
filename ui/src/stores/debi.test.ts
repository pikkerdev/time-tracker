import {debiInvoicesUrl} from './debi'
import type {DebiConnection} from 'src/api/types'

it('links to the invoices of the connected company', () => {
  const connection = {url: 'https://debi.ee', companyId: '3g'} as DebiConnection
  expect(debiInvoicesUrl(connection)).to.equal('https://debi.ee/sales-invoices?company=3g')
  expect(debiInvoicesUrl(connection, '5h')).to.equal('https://debi.ee/sales-invoices/5h?company=3g')
})
