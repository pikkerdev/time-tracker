<script lang="ts">
  import FormField from './FormField.svelte'

  export let label: string | undefined = undefined
  export let value: string | number = ''
  export let unit = ''
  export let min = 0
  export let maxlength = 10

  interface $$Events {input: FormEvent; change: FormEvent}
</script>

<FormField {label} type="number" {min} {maxlength} bind:value style="padding-right: {unit.length / 2 + 1.75}em" on:input on:change {...$$restProps}>
  <div slot="after" class="pointer-events-none absolute inset-y-0 right-3 flex items-center">
    <span class="unit text-sm text-stone-400">{unit}</span>
  </div>
</FormField>
