<script lang="ts">
  import Icon from 'src/icons/Icon.svelte'
  import {hideToast, toastStore, ToastType} from 'src/stores/toasts'
  import {fly} from 'svelte/transition'

  const icons = {
    [ToastType.SUCCESS]: ['circle-check', 'text-success-400'],
    [ToastType.WARNING]: ['alert-triangle', 'text-warning-400'],
    [ToastType.ERROR]: ['circle-x', 'text-danger-400'],
    [ToastType.INFO]: ['info-circle', 'text-info-400']
  }
</script>

<div class="pointer-events-none fixed inset-x-0 top-0 z-50 flex flex-col items-center gap-2 p-4 sm:top-auto sm:bottom-0 sm:items-end sm:p-6" aria-live="assertive">
  {#each $toastStore as toast (toast.id)}
    {@const [icon, color] = icons[toast.type]}
    <div class="toast pointer-events-auto flex w-full max-w-sm items-start gap-3 rounded-lg bg-ink py-3 pr-2 pl-4 text-white shadow-lg shadow-stone-900/20"
         transition:fly={{y: 12, duration: 200}}>
      <Icon name={icon} class="mt-0.5 size-4 {color}"/>
      <div class="flex-1 whitespace-pre-line text-sm">
        {#if toast.title}<p class="mb-0.5 font-medium">{toast.title}</p>{/if}
        <p class="text-stone-200">
          {#if toast.html}{@html toast.message}{:else}{toast.message}{/if}
        </p>
      </div>
      <button onclick={() => hideToast(toast)} class="-my-1 rounded p-1 text-stone-400 hover:text-white" aria-label="Close">
        <Icon name="x" class="size-4"/>
      </button>
    </div>
  {/each}
</div>
