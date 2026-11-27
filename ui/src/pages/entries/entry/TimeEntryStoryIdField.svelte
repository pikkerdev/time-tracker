<script lang="ts">
  import FormField from 'src/forms/FormField.svelte'
  import Icon from 'src/icons/Icon.svelte'

  export let label: string | undefined
  export let storyIds: string[] = []
  export let id: string|undefined = undefined
  export let required = true

  let value = ''

  function remove(i: number) {
    storyIds.splice(i, 1)
    storyIds = storyIds
  }

  function add(newValue: string) {
    storyIds.push(newValue)
    storyIds = storyIds
  }

  function handleInput(e: Event) {
    if (!storyIds) storyIds = []
    const target = e.target as HTMLInputElement
    value = target.value.replace(/\D/g, '')

    if (value.length === 9 && !storyIds.includes(value)) {
      add(value)
      value = ''
    }
  }

  function handlePaste(e: ClipboardEvent) {
    e.preventDefault()
    if (!storyIds) storyIds = []
    const pastedText = e.clipboardData?.getData('text') || ''
    const pastedValue = pastedText.match(/\d{9}/)

    if (pastedValue) {
      if (!storyIds.includes(pastedValue[0])){
        add(pastedValue[0])
        value = ''
      }
      else value = pastedValue[0]
    }
  }
</script>

<FormField {label} bind:id {required}>
  <input {id} {required} type="text" inputmode="numeric" maxlength="9" bind:value oninput={handleInput} onpaste={handlePaste} {...$$restProps}/>
  {#if storyIds?.length}
    <div class="mt-2 flex flex-wrap gap-1.5">
      {#each storyIds as s, i}
        <span class="inline-flex h-7 items-center gap-1.5 rounded-md bg-stone-100 pr-1 pl-2 text-xs font-medium tabular-nums text-stone-700 ring-1 ring-stone-200 ring-inset">
          <Icon name="storytracker" class="size-3.5"/>{s}
          <button type="button" class="rounded p-0.5 text-stone-400 hover:bg-stone-200 hover:text-ink" onclick={() => remove(i)} aria-label="Remove {s}">
            <Icon name="x" class="size-3"/>
          </button>
        </span>
      {/each}
    </div>
  {/if}
</FormField>
