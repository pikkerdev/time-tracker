<script lang="ts">
  import {replaceValues, t} from 'i18n'
  import api from 'src/api/api'
  import {initSession} from 'src/stores/auth'
  import Form from 'src/forms/Form.svelte'
  import FormField from 'src/forms/FormField.svelte'
  import Button from 'src/components/Button.svelte'
  import Logo from 'src/layout/Logo.svelte'
  import {navigate} from '@keksworks/svelte-tiny-router'
  import type {User} from 'src/api/types'

  let waitingForCode = false
  let email = '', code = ''

  async function submit() {
    if (waitingForCode) {
      const u = await api.post<User>('auth/email/code', {email, code})
      initSession(u)
      let to = location.hash.substring(1)
      if (!to || to == '/') to = u.isCustomer ? '/timeentries' : '/entry'
      navigate(to)
    } else {
      await api.post('auth/email', {email})
      waitingForCode = true
      code = ''
    }
  }
</script>

<svelte:head>
  <title>{t.login.title} · {t.title}</title>
</svelte:head>

<main class="flex min-h-screen flex-col items-center justify-center bg-stone-50 px-4 py-12">
  <div class="w-full max-w-sm">
    <Logo class="mb-10 justify-center"/>
    <div class="card px-6 py-7 shadow-xs sm:px-8">
      <h1 class="text-xl">{t.login.title}</h1>
      <p class="mt-1 text-sm text-stone-500">{t.home.intro}</p>

      <Form {submit} class="mt-6 flex flex-col gap-4">
        {#if waitingForCode}
          <p class="text-sm text-stone-600">{replaceValues(t.login.codeSent, {email})}</p>
          <FormField type="text" inputmode="numeric" autocomplete="one-time-code" class="lg" label={t.login.code} bind:value={code} autofocus/>
          <Button type="submit" class="primary lg w-full" label={t.general.confirm}/>
          <Button class="ghost w-full" label={t.general.back} onclick={() => waitingForCode = false}/>
        {:else}
          <a href="/oauth" class="btn default lg w-full">
            <img src="/img/google.svg" class="size-4" alt="">
            {t.login.continueWithGoogle}
          </a>
          <div class="flex items-center gap-3 text-xs text-stone-400">
            <span class="h-px flex-1 bg-stone-200"></span>{t.login.or}<span class="h-px flex-1 bg-stone-200"></span>
          </div>
          <FormField type="email" autocomplete="email" label={t.contacts.email} bind:value={email}/>
          <Button type="submit" class="primary lg w-full" label={t.login.sendCodeToEmail}/>
        {/if}
      </Form>
    </div>
    <p class="mt-6 text-center text-xs text-stone-400">{t.home.slogan}</p>
  </div>
</main>
