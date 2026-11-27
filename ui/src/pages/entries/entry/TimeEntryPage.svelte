<script lang="ts">
  import MainPageLayout from 'src/layout/MainPageLayout.svelte'
  import {formatHours, lang, replaceValues, t, today, toISODate} from 'i18n'
  import TimeEntryForm from 'src/pages/entries/TimeEntryForm.svelte'
  import type {Id, LocalDate, TimeEntry, TimeEntryView} from 'src/api/types'
  import api from 'src/api/api'
  import TimeEntryCard from 'src/pages/entries/entry/TimeEntryCard.svelte'
  import TimeEntryCalendar from 'src/pages/entries/TimeEntryCalendar.svelte'
  import Modal from 'src/components/Modal.svelte'
  import {showToast} from 'src/stores/toasts'
  import Button from 'src/components/Button.svelte'
  import {user} from 'src/stores/auth'

  let date = today
  let timeEntries: TimeEntryView[] = []
  let timeEntry: TimeEntry = {date} as TimeEntry
  let timeEntryHours: Record<LocalDate, Record<string, number>> = {}

  let editingTimeEntry: TimeEntry | false = false

  let dates = Array.from({length: 28}, (_, i) =>
    toISODate(new Date(), d => d.setDate(d.getDate() - i))).toReversed()

  async function loadEntries(date: string) {
    editingTimeEntry = false
    timeEntries = await api.get(`timeentries?userId=${$user.id}&from=${date}`)
    timeEntryHours = await api.get(`timeentries/user?from=${dates[0]}`)
  }

  async function handleDelete(id: Id<TimeEntry>) {
    if (confirm(t.general.deleteConfirm)) {
      await api.delete(`timeentries/${id}`)
      showToast(t.general.deleted)
      loadEntries(date)
    }
  }

  $: timeEntry.date = date
  $: loadEntries(date)
  $: totalHours = timeEntries.sum(e => e.entry.hours)
  $: dayTitle = new Date(date).toLocaleDateString(lang, {weekday: 'long', day: 'numeric', month: 'long'})
</script>

<MainPageLayout title={t.nav.logTime}>
  <svelte:fragment slot="after-title">
    {#if date != today}
      <Button label={t.timeEntries.today} onclick={() => date = today}/>
    {/if}
    <input type="date" class="input w-40" bind:value={date} max={today} title={t.timeEntries.date} aria-label={t.timeEntries.date}>
  </svelte:fragment>

  <TimeEntryCalendar bind:date {dates} {timeEntryHours}/>

  <div class="mt-6 grid grid-cols-1 items-start gap-8 lg:grid-cols-[minmax(0,1fr)_22rem]">
    <section class="order-2 lg:order-1">
      <div class="mb-3 flex items-baseline justify-between gap-4">
        <h2 class="text-base first-letter:uppercase">{dayTitle}</h2>
        {#if timeEntries.length}
          <div class="text-sm text-stone-500 tabular-nums">
            {replaceValues(t.timeEntries.entries, {count: timeEntries.length})} · <span class="font-semibold text-ink">{formatHours(totalHours)} h</span>
          </div>
        {/if}
      </div>
      {#if timeEntries.length}
        <div class="card divide-y divide-stone-100">
          {#each timeEntries as entry (entry.entry.id)}
            <TimeEntryCard {entry}>
              <Button class="ghost" size="sm" title={t.general.edit} icon="pencil" onclick={() => editingTimeEntry = entry.entry}/>
              <Button class="ghost danger-hover" size="sm" title={t.general.delete} icon="trash" onclick={() => handleDelete(entry.entry.id)}/>
            </TimeEntryCard>
          {/each}
        </div>
      {:else}
        <div class="rounded-lg border border-dashed border-stone-300 px-4 py-14 text-center text-sm text-stone-400">{t.timeEntries.noEntriesForDay}</div>
      {/if}
    </section>

    <aside class="card order-1 p-5 lg:sticky lg:top-8 lg:order-2">
      <h2 class="mb-4 text-base">{t.timeEntries.newEntry}</h2>
      <TimeEntryForm bind:timeEntry onSaved={() => loadEntries(date)}/>
    </aside>
  </div>
</MainPageLayout>

<Modal bind:show={editingTimeEntry} title={t.timeEntries.editEntry}>
  {#if editingTimeEntry}
    <TimeEntryForm bind:timeEntry={editingTimeEntry} onSaved={() => loadEntries(date)}/>
  {/if}
</Modal>
