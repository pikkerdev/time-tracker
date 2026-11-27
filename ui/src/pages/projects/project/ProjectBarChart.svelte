<script lang="ts">
  import SelectField from 'src/forms/SelectField.svelte'
  import SegmentedControl from 'src/components/SegmentedControl.svelte'
  import type {LocalDate, MonthlyStats} from 'src/api/types'
  import {formatAmount, formatHours, lang, t, toISODate} from 'i18n'

  type Mode = 'hours' | 'workValue' | 'revenue'

  export let data: Record<LocalDate, MonthlyStats> = {}
  export let label: string|undefined = undefined
  export let currency = 'EUR'

  const width = 640
  const height = 220
  const top = 20
  const bottom = 24
  const chartHeight = height - top - bottom
  const step = width / 12
  const barWidth = Math.min(28, step - 14)

  const currentYear = new Date().getFullYear()
  const rangeOptions = {
    last12: t.general.last12Months.trim(),
    ...Object.fromEntries(Array.from({length: Math.max(1, currentYear - 2026 + 1)}, (_, i) => [currentYear - i, currentYear - i]))
  }
  const modeOptions = {hours: t.invoices.hours, workValue: t.projects.workValue, revenue: t.projects.revenue}

  let mode: Mode = 'hours'
  let selectedRange: number | 'last12' = 'last12'

  function getMonths(range: number | 'last12') {
    return Array.from({length: 12}, (_, i) => range === 'last12'
      ? toISODate(new Date(), d => d.setFullYear(d.getFullYear(), d.getMonth() - 11 + i, 1))
      : toISODate(new Date(), d => d.setFullYear(range as number, i, 1)))
  }

  function getValue(stats: MonthlyStats | undefined, mode: Mode): number {
    if (!stats) return 0
    if (mode === 'hours') return stats.billedHours + stats.unbilledHours
    if (mode === 'workValue') return stats.workValue
    return stats.billedRevenue
  }

  function format(value: number) {
    return mode === 'hours' ? formatHours(value) : formatAmount(Math.round(value), currency).replace(/\.00(?=\s)/, '')
  }

  $: months = getMonths(selectedRange)
  $: values = months.map(m => getValue(data[m], mode))
  $: maxValue = Math.max(...values, 1)
  $: total = values.reduce((sum, v) => sum + v, 0)
</script>

<div class="flex flex-col gap-5">
  <div class="flex flex-wrap items-start justify-between gap-3">
    <div>
      <h3>{label ?? ''}</h3>
      <div class="mt-1 text-xl font-semibold tracking-tight tabular-nums text-ink">{format(total)}{mode === 'hours' ? ' h' : ''}</div>
    </div>
    <div class="flex flex-wrap items-center gap-2">
      <SegmentedControl bind:value={mode} options={modeOptions}/>
      <SelectField bind:value={selectedRange} options={rangeOptions} title={t.general.choosePeriod}/>
    </div>
  </div>

  <svg class="w-full overflow-visible" viewBox="0 0 {width} {height}" role="img" aria-label={label}>
    {#each [0.5, 1] as f}
      <line x1="0" x2={width} y1={top + chartHeight * (1 - f)} y2={top + chartHeight * (1 - f)} class="stroke-stone-100" stroke-dasharray="2 3"/>
    {/each}
    <line x1="0" x2={width} y1={top + chartHeight} y2={top + chartHeight} class="stroke-stone-200"/>
    {#each months as month, i}
      {@const value = values[i]}
      {@const barHeight = value / maxValue * chartHeight}
      {@const x = i * step + (step - barWidth) / 2}
      {@const last = i === months.length - 1 && selectedRange === 'last12'}
      <g class="group">
        <title>{new Date(month).toLocaleDateString(lang, {year: 'numeric', month: 'long'})}: {format(value)}</title>
        <rect x={i * step} y={top} width={step} height={chartHeight} class="fill-transparent group-hover:fill-stone-50"/>
        {#if value > 0}
          <rect {x} y={top + chartHeight - barHeight} width={barWidth} height={barHeight} rx="3"
                class={last ? 'fill-gold' : 'fill-ink'}/>
          <text x={x + barWidth / 2} y={top + chartHeight - barHeight - 6} text-anchor="middle" class="fill-stone-600 text-[10px] tabular-nums">{format(value)}</text>
        {/if}
        <text x={x + barWidth / 2} y={height - 6} text-anchor="middle" class="fill-stone-400 text-[10px]">
          {new Date(month).toLocaleDateString(lang, {month: 'short'}).replace('.', '')}
        </text>
      </g>
    {/each}
  </svg>
</div>
