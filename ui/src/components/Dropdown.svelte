<script lang="ts">
  import {fade} from 'svelte/transition'

  export let open = false
  export let title = ''
  let dropdown: HTMLElement
  let menu: HTMLElement
  let position = ''

  function toggle() {
    const r = dropdown.getBoundingClientRect()
    const below = r.bottom + 220 < innerHeight
    position = `right: ${innerWidth - r.right}px; ${below ? `top: ${r.bottom + 4}px` : `bottom: ${innerHeight - r.top + 4}px`}`
    open = !open
  }

  function handleOutsideClick(e: Event) {
    if (open && (!dropdown.contains(e.target as Node) || menu?.contains(e.target as Node))) open = false
  }

  function handleEscape(e: KeyboardEvent) {
    if (open && e.key === 'Escape') open = false
  }
</script>

<svelte:body on:click={handleOutsideClick} on:keyup={handleEscape}/>
<svelte:window on:scroll|capture={() => open = false} on:resize={() => open = false}/>

<div class="shrink-0 {$$props.wrapperClass ?? ''}" bind:this={dropdown}>
  <button onclick={toggle} type="button" {title} aria-label={title || undefined} aria-expanded={open} class={$$props.triggerClass ?? ''}>
    <slot/>
  </button>

  {#if open}
    <div transition:fade={{duration: 100}} bind:this={menu} role="menu" style={position}
         class="fixed z-30 min-w-44 overflow-hidden rounded-lg border border-stone-200 bg-white py-1 text-left shadow-lg shadow-stone-900/5 {$$props.class ?? ''}">
      <slot name="open"/>
    </div>
  {/if}
</div>
