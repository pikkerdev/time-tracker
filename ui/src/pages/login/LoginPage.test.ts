import {render} from '@testing-library/svelte'
import LoginPage from './LoginPage.svelte'
import {t} from 'i18n'

it('renders google and email login options', () => {
  const {container} = render(LoginPage)
  expect(container.querySelector('a[href="/oauth"]')!.textContent).to.contain(t.login.continueWithGoogle)
  expect(container.querySelector('input[type=email]')).to.exist
})
