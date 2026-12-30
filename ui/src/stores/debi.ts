import {writable} from 'svelte/store'
import {replaceValues, resolve, t} from 'i18n'
import {type DebiConnection, type DebiSettings, type Invoice, InvoiceDebiState} from 'src/api/types'
import api from 'src/api/api'
import {showToast, ToastType} from 'src/stores/toasts'

export const debi = writable<DebiConnection | undefined>()

export async function loadDebi() {
  return updateDebi(await api.get<DebiSettings>('debi'))
}

export function updateDebi(settings: DebiSettings) {
  debi.set(settings.connection)
  return settings
}

export function debiInvoicesUrl(connection: DebiConnection, invoiceId?: string) {
  return `${connection.url}/sales-invoices${invoiceId ? `/${invoiceId}` : ''}?company=${connection.companyId}`
}

export function showDebiResult(invoice: Invoice) {
  if (invoice.debiState == InvoiceDebiState.REFUSED) showToast(resolve(invoice.debiError!) ?? invoice.debiError, {type: ToastType.ERROR})
  else if (invoice.debiState == InvoiceDebiState.QUEUED) showToast(t.debi.queuedHelp, {type: ToastType.WARNING})
  else showToast(replaceValues(t.debi.created, {number: invoice.debiNumber}))
}
