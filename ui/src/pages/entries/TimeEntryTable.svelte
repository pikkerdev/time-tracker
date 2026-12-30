<script lang="ts">
  import {type Id, InvoiceDebiState, InvoiceStatus, type TimeEntry, type TimeEntryView} from 'src/api/types'
  import {formatAmount, formatDate, formatHours, t} from 'i18n'
  import SortableTable from 'src/components/SortableTable.svelte'
  import TimeEntryForm from 'src/pages/entries/TimeEntryForm.svelte'
  import Modal from 'src/components/Modal.svelte'
  import Button from 'src/components/Button.svelte'
  import Badge from 'src/components/Badge.svelte'
  import api from 'src/api/api'
  import {showToast} from 'src/stores/toasts'
  import {user} from 'src/stores/auth'
  import {debi, debiInvoicesUrl} from 'src/stores/debi'
  import {debiStateLabels, debiStateTones, statusLabels, statusTones} from 'src/pages/invoices/invoiceUtils'

  export let timeEntries: TimeEntryView[]
  export let onSaved: () => void = () => {}
  export let selectedEntryIds: string[] = []
  export let selectEntries = false

  let timeEntry: TimeEntryView
  let show = false

  async function deleteEntry(id: Id<TimeEntry>) {
    if (confirm(t.general.deleteConfirm)) {
      await api.delete(`timeentries/${id}`)
      showToast(t.general.deleted)
      timeEntries = timeEntries.filter(i => i.entry.id !== id)
    }
  }

  $: invoiceUrl = (e: TimeEntryView) => {
    if (e.invoice?.debiId && $debi) return debiInvoicesUrl($debi, e.invoice.debiId)
    return e.invoice?.debiState ? undefined : `/invoices/${e.entry.invoiceId}`
  }

  function toggleEntry(entryId: string) {
    selectedEntryIds = selectedEntryIds.includes(entryId)
      ? selectedEntryIds.filter(id => id !== entryId)
      : [...selectedEntryIds, entryId]
  }

  $: if (timeEntries && selectEntries) selectedEntryIds = timeEntries.filter(e => !e.entry.invoiceId).map(e => e.entry.id)
  $: if (!selectEntries) selectedEntryIds = []
</script>

<SortableTable columns={[
    selectEntries && '',
    [t.timeEntries.date, e => e.entry.date],
    [t.projects.project, e => `${e.customerName} ${e.projectName}`],
    [t.users.name, e => e.userName],
    [t.timeEntries.activity, e => e.entry.activity],
    [t.timeEntries.description, e => e.entry.description],
    [t.timeEntries.hours, e => e.entry.hours],
    [t.projects.hourlyRate, e => e.entry.hourlyRate],
    ''
  ]} rightAlign={[t.timeEntries.hours, t.projects.hourlyRate]}
  items={timeEntries} let:item={e}>
  {@const invoiced = !!e.entry.invoiceId}
  <tr class:bg-stone-50={selectEntries && selectedEntryIds.includes(e.entry.id)}>
    {#if selectEntries}
      <td class="w-10 pr-0!">
        {#if !invoiced}
          <input type="checkbox" checked={selectedEntryIds.includes(e.entry.id)} onchange={() => toggleEntry(e.entry.id)} aria-label={t.timeEntries.selected}>
        {/if}
      </td>
    {/if}
    <td class="whitespace-nowrap tabular-nums text-stone-600">{formatDate(e.entry.date)}</td>
    <td class="max-w-56">
      <div class="truncate font-medium text-ink">{e.projectName}</div>
      <div class="truncate text-xs text-stone-500">{e.customerName}</div>
    </td>
    <td class="whitespace-nowrap">{e.userName}</td>
    <td class="whitespace-nowrap">{e.entry.activity}</td>
    <td class="min-w-48 max-w-md text-stone-600">
      <div class="line-clamp-2" title={e.entry.description}>{e.entry.description ?? ''}</div>
    </td>
    <td class="num font-medium text-ink">{formatHours(e.entry.hours)}</td>
    <td class="num text-stone-600">{formatAmount(e.entry.hourlyRate)}</td>
    <td class="w-px whitespace-nowrap">
      <div class="flex items-center justify-end gap-0.5">
        {#if invoiced}
          {#if $user.isAdmin}
            <a href={invoiceUrl(e)} target="_blank" title={t.invoices.preview}>
              {#if e.invoice}
                {#if e.invoice.debiState && (e.invoice.debiState != InvoiceDebiState.CREATED || e.invoice.status == InvoiceStatus.CREATED)}
                  <Badge tone={debiStateTones[e.invoice.debiState]}>{debiStateLabels[e.invoice.debiState]}</Badge>
                {:else}
                  <Badge tone={statusTones[e.invoice.status]}>{statusLabels[e.invoice.status]}</Badge>
                {/if}
                {#if e.invoice.number}<div class="mt-0.5 text-xs text-stone-500">#{e.invoice.number}</div>{/if}
              {:else}
                <Badge class="hover:bg-stone-200">#{e.entry.invoiceId}</Badge>
              {/if}
            </a>
          {:else}
            <Badge label={t.timeEntries.invoiced}/>
          {/if}
        {:else if !$user.isCustomer}
          <Button class="ghost" size="sm" icon="pencil" title={t.general.edit} onclick={() => {timeEntry = e; show = true}}/>
          <Button class="ghost danger-hover" size="sm" icon="trash" title={t.general.delete} onclick={() => deleteEntry(e.entry.id)}/>
        {/if}
      </div>
    </td>
  </tr>
</SortableTable>

<Modal title={t.timeEntries.editEntry} bind:show>
  {#if show}
    <TimeEntryForm bind:timeEntry={timeEntry.entry} {onSaved} bind:show/>
  {/if}
</Modal>
