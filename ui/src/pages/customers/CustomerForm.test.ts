import {render} from '@testing-library/svelte'
import CustomerForm from './CustomerForm.svelte'
import {t} from 'i18n'

it('renders all customer fields', () => {
  const {container} = render(CustomerForm, {customer: {name: 'Acme'} as any})
  expect(container.querySelectorAll('input')).to.have.length(7)
  expect((container.querySelector('input') as HTMLInputElement).value).to.eq('Acme')
  expect(container.textContent).to.contain(t.customers.vatId)
})
