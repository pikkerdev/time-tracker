<script lang="ts">
  export let options: Record<string, string>
  export let value: string
  export let label = ''
  export let onchange: (value: string) => void = () => {}
</script>

<div class="segmented inline-flex h-9 shrink-0 items-center rounded-md bg-stone-100 p-0.5 text-[13px] font-medium" role="radiogroup" aria-label={label || undefined}>
  {#each Object.entries(options) as [key, text]}
    <button type="button" role="radio" aria-checked={value === key} onclick={() => onchange(value = key)}
            class="h-full rounded-[5px] px-3 whitespace-nowrap transition-colors {value === key ? 'bg-white text-ink shadow-xs ring-1 ring-stone-900/5' : 'text-stone-500 hover:text-ink'}">
      {text}
    </button>
  {/each}
</div>
