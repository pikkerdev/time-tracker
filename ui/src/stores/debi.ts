import {writable} from 'svelte/store'
import type {DebiConnection, DebiSettings} from 'src/api/types'
import api from 'src/api/api'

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
