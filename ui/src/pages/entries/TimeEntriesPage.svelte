<script lang="ts">
  import MainPageLayout from 'src/layout/MainPageLayout.svelte'
  import {type Id, type Project, type TimeEntryView, type User} from 'src/api/types'
  import api from 'src/api/api'
  import {formatAmount, formatHours, replaceValues, t, today, toISODate} from 'i18n'
  import DebiNotices from 'src/pages/entries/DebiNotices.svelte'
  import TimeEntryTable from 'src/pages/entries/TimeEntryTable.svelte'
  import {user} from 'src/stores/auth'
  import MonthSelectField from 'src/forms/MonthSelectField.svelte'
  import ProjectSelect from 'src/pages/projects/ProjectSelect.svelte'
  import UserSelect from 'src/pages/users/UserSelect.svelte'
  import Button from 'src/components/Button.svelte'
  import Modal from 'src/components/Modal.svelte'
  import InvoiceForm from 'src/pages/invoices/InvoiceForm.svelte'
  import TimeEntriesHourlyRatesForm from 'src/pages/entries/TimeEntriesHourlyRatesForm.svelte'
  import {fly} from 'svelte/transition'

  export let projectId: Id<Project> = ''
  export let selectedEntryIds: string[] = []

  let timeEntries: TimeEntryView[]
  let userId: Id<User> = ''
  let from = toISODate(today, d => d.setDate(d.getDate() - 29))
  let to = today
  let createInvoice = false
  let editEntries = false
  let selectEntries = false
  let debiNotices: DebiNotices | undefined

  async function loadEntries(from: string, to: string, projectId: Id<Project>, userId: Id<User>) {
    const params = new URLSearchParams({from, to})
    if (projectId) params.append('projectId', projectId)
    if (userId) params.append('userId', userId)
    timeEntries = await api.get(`timeentries?${params}`)
  }

  function onSaved(updatedEntries: TimeEntryView[]) {
    const updatedMap = new Map(updatedEntries.map(e => [e.entry.id, e]))
    timeEntries = timeEntries.map(e => updatedMap.get(e.entry.id) ?? e)
  }

  async function onInvoiced() {
    selectEntries = false
    await Promise.all([loadEntries(from, to, projectId, userId), debiNotices?.load()])
  }

  $: if (from && to) loadEntries(from, to, projectId, userId)

  $: totalHours = timeEntries?.sum(e => e.entry.hours) ?? 0

  $: {
    if (!from || !to) from ||= to
    to ||= from
  }

  $: totalAmount = timeEntries?.filter(e => selectedEntryIds.includes(e.entry.id) && !e.entry.invoiceId)
    .sum(e => e.entry.hourlyRate * e.entry.hours)

  $: if (!projectId) {
    selectedEntryIds = []
    selectEntries = false
  }
</script>

<MainPageLayout title={t.timeEntries.title}>
  <svelte:fragment slot="after-title">
    {#if $user.isAdmin}
      <Button class={selectEntries ? 'default' : 'primary'} icon={selectEntries ? 'x' : 'check'} disabled={!projectId}
              title={projectId ? '' : t.invoices.chooseProject}
              label={selectEntries ? t.timeEntries.stopSelecting : t.timeEntries.selectEntries} onclick={() => selectEntries = !selectEntries}/>
    {/if}
  </svelte:fragment>

  <svelte:fragment slot="toolbar">
    <ProjectSelect bind:projectId class="w-full sm:w-64"/>
    {#if $user.isAdmin}
      <UserSelect bind:userId class="w-full sm:w-44"/>
    {/if}
    <MonthSelectField bind:from bind:to emptyOption={t.general.choosePeriod} title={t.general.choosePeriod} class="w-full sm:w-44"/>
    <div class="flex items-center gap-1.5">
      <input type="date" class="input w-38" bind:value={from} max={[to, today].min()} title={t.timeEntries.fromDate} aria-label={t.timeEntries.fromDate}>
      <span class="text-stone-400">–</span>
      <input type="date" class="input w-38" bind:value={to} min={from} max={today} title={t.timeEntries.toDate} aria-label={t.timeEntries.toDate}>
    </div>
    {#if timeEntries}
      <div class="ml-auto text-sm text-stone-500 tabular-nums">
        {replaceValues(t.timeEntries.entries, {count: timeEntries.length})} · <span class="font-semibold text-ink">{formatHours(totalHours)} h</span>
      </div>
    {/if}
  </svelte:fragment>

  {#if $user.isAdmin}
    <DebiNotices bind:this={debiNotices} onChanged={() => from && to && loadEntries(from, to, projectId, userId)}/>
  {/if}

  <TimeEntryTable bind:selectedEntryIds {selectEntries} {timeEntries} onSaved={() => from && to && loadEntries(from, to, projectId, userId)}/>

  {#if selectedEntryIds.length > 0 && $user.isAdmin}
    <div class="h-20"></div>
    <div transition:fly={{y: 16, duration: 200}}
         class="fixed inset-x-4 bottom-4 z-20 flex flex-wrap items-center gap-x-5 gap-y-2 rounded-xl bg-ink py-2.5 pr-2.5 pl-5 text-sm text-white shadow-xl shadow-stone-900/20
                sm:inset-x-auto sm:left-1/2 sm:-translate-x-1/2 lg:ml-30">
      <span class="text-stone-300 tabular-nums">{t.timeEntries.selected}: <span class="font-medium text-white">{selectedEntryIds.length}</span></span>
      <span class="font-semibold tabular-nums">{formatAmount(totalAmount)}</span>
      <div class="ml-auto flex gap-1.5">
        <Button class="ghost text-stone-300! hover:bg-white/10! hover:text-white!" size="sm" label={t.timeEntries.changeRate} onclick={() => editEntries = true}/>
        <Button class="bg-white text-ink hover:bg-stone-100" size="sm" label={t.invoices.create} onclick={() => createInvoice = true}/>
      </div>
    </div>
  {/if}
</MainPageLayout>

<Modal title={t.invoices.create} bind:show={createInvoice} wide>
  <InvoiceForm {selectedEntryIds} bind:show={createInvoice} onSaved={onInvoiced}/>
</Modal>

<Modal title={t.timeEntries.changeRate} bind:show={editEntries}>
  <TimeEntriesHourlyRatesForm {selectedEntryIds} {onSaved} bind:show={editEntries}/>
</Modal>
