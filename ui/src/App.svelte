<script lang="ts">
  import {t} from 'i18n'
  import Toasts from 'src/components/Toasts.svelte'
  import HomePage from 'src/pages/home/HomePage.svelte'
  import CustomersPage from 'src/pages/customers/CustomersPage.svelte'
  import ProjectsPage from 'src/pages/projects/ProjectsPage.svelte'
  import ProjectPage from 'src/pages/projects/project/ProjectPage.svelte'
  import UsersPage from 'src/pages/users/UsersPage.svelte'
  import Sidebar from 'src/layout/Sidebar.svelte'
  import TimeEntriesPage from 'src/pages/entries/TimeEntriesPage.svelte'
  import TimeEntryPage from 'src/pages/entries/entry/TimeEntryPage.svelte'
  import {onMount} from 'svelte'
  import {user} from 'src/stores/auth'
  import InvoicesPage from 'src/pages/invoices/InvoicesPage.svelte'
  import {activePath, navigate, Route, Router} from '@keksworks/svelte-tiny-router'
  import InvoicePage from 'src/pages/invoices/invoice/InvoicePage.svelte'
  import LoginPage from 'src/pages/login/LoginPage.svelte'

  onMount(() => {
    if ($user && location.pathname == '/')
      if ($user.isCustomer)
        navigate('/timeentries')
      else
        navigate('/entry')
  })
</script>

<svelte:head>
  <title>{t.title}</title>
</svelte:head>

<Toasts/>

<div class="min-h-screen lg:flex">
  {#if $user && !$activePath.startsWith('/invoices/')}
    <Sidebar/>
  {/if}
  <div class="flex min-w-0 flex-1 flex-col">
    <Router>
      <Route path="/" component={HomePage}/>
      <Route path="/login" component={LoginPage}/>
      <Route path="/entry" component={TimeEntryPage}/>
      <Route path="/customers" component={CustomersPage}/>
      <Route path="/projects" component={ProjectsPage}/>
      <Route path="/projects/:id" component={ProjectPage}/>
      <Route path="/timeentries" component={TimeEntriesPage}/>
      <Route path="/customers/:customerId/projects" component={ProjectsPage}/>
      <Route path="/users" component={UsersPage}/>
      <Route path="/invoices" component={InvoicesPage}/>
      <Route path="/invoices/:id" component={InvoicePage}/>
    </Router>
  </div>
</div>
