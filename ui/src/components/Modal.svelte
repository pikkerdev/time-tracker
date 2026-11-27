<script lang="ts">
  import {fade, scale} from 'svelte/transition'
  import {onDestroy} from 'svelte'
  import {t} from 'i18n'
  import Button from 'src/components/Button.svelte'

  export let title: string = ''
  export let show: any|false = true
  export let wide = false

  let modal: HTMLElement
  $: if (modal) document.body.appendChild(modal)
  $: document.body.classList.toggle('modal-open', !!show)

  function close() {
    show = false
  }

  function onkeyup(e: KeyboardEvent) {
    if (show && e.code === 'Escape') close()
  }

  onDestroy(() => {
    document.body.classList.remove('modal-open')
    modal?.remove()
  })
</script>

<svelte:window {onkeyup}/>

{#if show}
  <div bind:this={modal} class="modal fixed inset-0 z-40 overflow-y-auto">
    <div class="fixed inset-0 bg-stone-900/30" transition:fade={{duration: 150}} onclick={close} role="presentation"></div>
    <div class="relative flex min-h-full items-start justify-center p-4 sm:items-center sm:p-6">
      <div class="relative w-full {wide ? 'max-w-3xl' : 'max-w-lg'} rounded-xl bg-white shadow-xl shadow-stone-900/10 ring-1 ring-stone-900/5"
           role="dialog" aria-modal="true" aria-label={title || undefined} transition:scale={{start: 0.97, duration: 150}}>
        <div class="flex items-center justify-between gap-4 px-6 pt-5">
          <h2 class="text-base">{title}</h2>
          <Button class="ghost -mr-2" size="sm" icon="x" title={t.general.close} onclick={close}/>
        </div>
        <div class="px-6 pt-4 pb-6">
          <slot/>
        </div>
      </div>
    </div>
  </div>
{/if}
