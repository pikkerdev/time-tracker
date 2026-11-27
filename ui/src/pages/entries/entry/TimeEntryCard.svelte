<script lang="ts">
  import type {TimeEntryView} from 'src/api/types'
  import {formatHours, t} from 'i18n'
  import Icon from 'src/icons/Icon.svelte'

  export let entry: TimeEntryView
</script>

<div class="entry group flex items-start gap-4 px-4 py-3.5">
  <div class="w-12 shrink-0 pt-px text-right text-[15px] font-semibold tabular-nums text-ink">
    {formatHours(entry.entry.hours)}<span class="ml-0.5 text-xs font-normal text-stone-400">h</span>
  </div>
  <div class="min-w-0 flex-1">
    <div class="flex flex-wrap items-baseline gap-x-2">
      <span class="text-sm font-medium text-ink">{entry.entry.activity}</span>
      <a href="/projects/{entry.entry.projectId}" class="truncate text-[13px] text-stone-500 hover:text-ink">{entry.customerName} · {entry.projectName}</a>
    </div>
    {#if entry.entry.description}
      <p class="mt-1 text-sm whitespace-pre-line text-stone-600">{entry.entry.description}</p>
    {/if}
    {#if entry.entry.storyIds?.length}
      <div class="mt-1.5 flex flex-wrap gap-x-3 text-xs text-stone-400 tabular-nums">
        {#each entry.entry.storyIds as s}<span>#{s}</span>{/each}
      </div>
    {/if}
  </div>
  {#if entry.entry.invoiceId}
    <span class="flex h-8 items-center px-2 text-stone-300" title={t.timeEntries.invoiced}><Icon name="lock" class="size-4"/></span>
  {:else}
    <div class="flex shrink-0 gap-0.5 transition-opacity pointer-fine:opacity-0 pointer-fine:group-hover:opacity-100 focus-within:opacity-100">
      <slot/>
    </div>
  {/if}
</div>
