<script lang="ts">
  import {formatAmount, t} from 'i18n'
  import Modal from 'src/components/Modal.svelte'
  import SortableTable from 'src/components/SortableTable.svelte'
  import {type InvoiceView} from 'src/api/types'
  import {groupByCustomer} from 'src/pages/invoices/invoiceUtils'

  export let invoices: InvoiceView[] = []
  export let show: 'unpaid' | 'overdue' | false = false

  let selectedProjects = new Set<string>()

  const projectKey = (customerName: string, projectName: string) => `${customerName}\u0000${projectName}`

  $: customerRows = groupByCustomer(invoices).map(c => ({
    ...c,
    projects: c.projects.map(p => ({...p, checked: selectedProjects.has(projectKey(c.customerName, p.projectName))}))
  }))

  $: selectedTotal = customerRows.reduce((sum, c) =>
    sum + c.projects.filter(p => p.checked).reduce((s, p) => s + p.total, 0), 0)

  $: if (!show) selectedProjects = new Set()

  function toggleProject(customerName: string, projectName: string, checked: boolean) {
    const key = projectKey(customerName, projectName)
    if (checked) selectedProjects.add(key)
    else selectedProjects.delete(key)
    selectedProjects = new Set(selectedProjects)
  }

  function toggleCustomer(customerName: string, projects: {projectName: string}[], checked: boolean) {
    for (const p of projects) toggleProject(customerName, p.projectName, checked)
  }

  function indeterminate(node: HTMLInputElement, value: boolean) {
    node.indeterminate = value
    return {update: (v: boolean) => node.indeterminate = v}
  }
</script>

<Modal title={show === 'overdue' ? t.invoices.overdue : t.invoices.unpaid} bind:show>
  {#if show}
    <SortableTable items={customerRows} columns={[
      [t.customers.customer, c => c.customerName],
      [t.invoices.amountWithVat, c => c.total],
      ''
    ]} rightAlign={[t.invoices.amountWithVat]} let:item={c}>
      <tr>
        <td class="font-medium text-ink">{c.customerName}</td>
        <td class="num font-medium text-ink">{formatAmount(c.total)}</td>
        <td class="w-px">
          <input type="checkbox" aria-label={c.customerName}
                 checked={c.projects.length > 0 && c.projects.every(p => p.checked)}
                 use:indeterminate={c.projects.some(p => p.checked) && !c.projects.every(p => p.checked)}
                 onchange={e => toggleCustomer(c.customerName, c.projects, (e.currentTarget as HTMLInputElement).checked)}>
        </td>
      </tr>
      {#each c.projects as p}
        <tr>
          <td class="pl-8! text-stone-500">{p.projectName}</td>
          <td class="num text-stone-500">{formatAmount(p.total)}</td>
          <td class="w-px">
            <input type="checkbox" checked={p.checked} aria-label={p.projectName}
                   onchange={e => toggleProject(c.customerName, p.projectName, (e.currentTarget as HTMLInputElement).checked)}>
          </td>
        </tr>
      {/each}
    </SortableTable>
    {#if selectedTotal > 0}
      <div class="mt-4 flex items-center justify-between rounded-lg bg-stone-100 px-4 py-3 text-sm">
        <span class="text-stone-600">{t.invoices.selected}</span>
        <strong class="font-semibold tabular-nums text-ink">{formatAmount(selectedTotal)}</strong>
      </div>
    {/if}
  {/if}
</Modal>
