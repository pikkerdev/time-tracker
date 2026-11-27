<script lang="ts">
  export let label: string
  export let value: string | number
  export let hint = ''
  export let tone: ''|'danger'|'success' = ''
  export let onclick: (() => void) | undefined = undefined
</script>

<svelte:element this={onclick ? 'button' : 'div'} {onclick} type={onclick ? 'button' : undefined} role={onclick ? undefined : 'group'}
                class="stat flex flex-col gap-1 bg-white px-4 py-3.5 text-left {onclick ? 'cursor-pointer hover:bg-stone-50 transition-colors' : ''}">
  <span class="flex items-center justify-between gap-2 text-[13px] text-stone-500">{label}<slot name="label"/></span>
  <span class="text-xl font-semibold tracking-tight tabular-nums whitespace-nowrap"
        class:text-ink={!tone} class:text-danger-600={tone === 'danger'} class:text-success-600={tone === 'success'}>{value}</span>
  {#if hint}<span class="text-xs text-stone-400 tabular-nums">{hint}</span>{/if}
  <slot/>
</svelte:element>
