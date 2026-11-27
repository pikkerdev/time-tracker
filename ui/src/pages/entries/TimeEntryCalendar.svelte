<script lang="ts">
  import type {LocalDate} from 'src/api/types'
  import {onMount} from 'svelte'
  import {formatHours, lang, today} from 'i18n'

  export let dates: LocalDate[]
  export let timeEntryHours: Record<LocalDate, Record<string, number>>
  export let date = today

  const dayHours = 8

  function total(hours: Record<string, number> = {}) {
    return Object.values(hours).reduce((sum, h) => sum + h, 0)
  }

  function segments(hours: Record<string, number> = {}) {
    const scale = Math.max(dayHours, total(hours))
    return Object.entries(hours).filter(([, h]) => h > 0).map(([color, h]) => ({color, width: h / scale * 100}))
  }

  function parts(d: LocalDate) {
    const day = new Date(d)
    return {
      weekday: day.toLocaleDateString(lang, {weekday: 'short'}).replace('.', ''),
      day: day.getDate(),
      month: day.getDate() == 1 ? day.toLocaleDateString(lang, {month: 'short'}) : '',
      weekend: [0, 6].includes(day.getDay())
    }
  }

  let container: HTMLElement
  onMount(() => container.scrollTo({left: container.scrollWidth}))
</script>

<div bind:this={container} class="day-strip -mx-1 flex gap-1 overflow-x-auto px-1 pb-2 [scrollbar-width:thin]">
  {#each dates ?? [] as d (d)}
    {@const p = parts(d)}
    {@const hours = total(timeEntryHours[d])}
    {@const selected = d == date}
    <button type="button" onclick={() => date = d} aria-pressed={selected}
            class="day relative flex w-12 shrink-0 flex-col items-center gap-1.5 rounded-lg pt-2 pb-2.5 transition-colors
                   {selected ? 'bg-ink text-white' : 'hover:bg-stone-100'}">
      <span class="text-[11px] uppercase tracking-wide {selected ? 'text-white/60' : p.weekend ? 'text-stone-300' : 'text-stone-400'}">{p.month || p.weekday}</span>
      <span class="text-[15px] font-medium tabular-nums leading-none {selected ? '' : p.weekend ? 'text-stone-400' : 'text-ink'}">{p.day}</span>
      <span class="flex h-1 w-7 overflow-hidden rounded-full {selected ? 'bg-white/20' : 'bg-stone-200/80'}">
        {#each segments(timeEntryHours[d]) as s}
          <span class="h-full" style="width: {s.width}%; background-color: {s.color}"></span>
        {/each}
      </span>
      <span class="text-[11px] tabular-nums leading-none {selected ? 'text-white/80' : hours ? 'text-stone-600' : 'text-stone-300'}">{hours ? formatHours(hours) : '–'}</span>
      {#if d == today}
        <span class="absolute top-1 right-1.5 size-1 rounded-full bg-gold"></span>
      {/if}
    </button>
  {/each}
</div>
