import {render} from '@testing-library/svelte'
import ProjectCard from './ProjectCard.svelte'
import {type Project, Status} from 'src/api/types'
import {t} from 'i18n'

const project: Project = {id: '1', name: 'Alpha', customerId: '2', customerName: 'Acme', color: '#ff0000', currency: 'EUR',
  budget: 1000, spent: 1200, activities: [], hourlyRates: {}, status: Status.ACTIVE}

it('renders project with budget warning', () => {
  const {container} = render(ProjectCard, {project})
  const card = container.querySelector('.project-card')!
  expect(card.getAttribute('href')).to.eq('/projects/1')
  expect(card.textContent).to.contain('Alpha')
  expect(card.textContent).to.contain('Acme')
  expect(card.textContent).to.contain(t.projects.overBudget)
})
