export type Entity<T extends Entity<T>> = {id: Id<T>}

// class auth.ApiKey
export interface ApiKey {key: string; name: string; createdAt: Instant; id: Id<ApiKey>}
// class auth.EmailCodeRequest
export interface EmailCodeRequest {email: Email; code: string}
// class auth.EmailRequest
export interface EmailRequest {email: Email}
// class db.Status
export enum Status {ACTIVE = 'ACTIVE', DELETED = 'DELETED'}
// class customers.Customer
export interface Customer {name: string; legalName?: string; businessRegistryCode?: string; legalAddress?: string; vatId?: string; invoiceEmail?: Email; phone?: Phone; status: Status; updatedAt?: Instant; id: Id<Customer>}
// class debi.DebiCompany
export interface DebiCompany {companyId: string; companyName: string; readOnly: boolean}
// class debi.DebiConnection
export interface DebiConnection {url: string; companyId: string; companyName: string; enabled: boolean; syncedAt?: Instant; syncError?: string; id: Id<DebiConnection>}
// class debi.DebiConnectionRequest
export interface DebiConnectionRequest {url: string; apiKey: string}
// class debi.DebiCustomer
export interface DebiCustomer {name: string; regCode?: string; vatNumber?: string; countryCode?: string; address?: string; email?: string}
// class debi.DebiInvoice$Status
export enum DebiInvoiceStatus {DRAFT = 'DRAFT', CONFIRMED = 'CONFIRMED', SENT = 'SENT', PARTLY_PAID = 'PARTLY_PAID', PAID = 'PAID', CREDITED = 'CREDITED'}
// class debi.DebiInvoice
export interface DebiInvoice {id: string; externalId?: string; number: string; status: DebiInvoiceStatus; netAmount: number; grossAmount: number; openAmount: number; creditedNetAmount: number; creditedGrossAmount: number; billed: number; unpaid: number}
// class debi.DebiInvoiceLine
export interface DebiInvoiceLine {description: string; quantity: number; unitPrice: number}
// class debi.DebiInvoiceQuery
export interface DebiInvoiceQuery {externalIds: Array<string>; numbers: Array<string>}
// class debi.DebiInvoiceRequest
export interface DebiInvoiceRequest {externalId: string; organization: DebiCustomer; issueDate: LocalDate; dueDate: LocalDate; currency: string; notes?: string; project: string; lines: Array<DebiInvoiceLine>}
// class debi.DebiSettings
export interface DebiSettings {connection?: DebiConnection; unlinkedInvoices: number}
// class invoices.Invoice$DebiState
export enum InvoiceDebiState {QUEUED = 'QUEUED', REFUSED = 'REFUSED', CREATED = 'CREATED', CREDITED = 'CREDITED', KEPT = 'KEPT'}
// class invoices.Invoice$Status
export enum InvoiceStatus {CREATED = 'CREATED', SENT = 'SENT', PAID = 'PAID'}
// class invoices.InvoiceId
export type InvoiceId = number
// class projects.ProjectMember$Role
export enum ProjectMemberRole {DEVELOPER = 'DEVELOPER', ARCHITECT = 'ARCHITECT', INTERN = 'INTERN', CUSTOMER = 'CUSTOMER'}
// class projects.Project
export interface Project {customerId: Id<Customer>; name: string; description?: string; hourlyRates: Partial<Record<ProjectMemberRole, number>>; currency: string; budget: number; spent: number; storyTrackerId?: number; activities: Array<string>; updatedAt?: Instant; status: Status; color: string; customerName?: string; id: Id<Project>}
// class invoices.InvoiceRow$Type
export enum InvoiceRowType {CUSTOM = 'CUSTOM', TIMEENTRY = 'TIMEENTRY', CORRECTION = 'CORRECTION', LATE_FEE = 'LATE_FEE'}
// class invoices.InvoiceRow
export interface InvoiceRow {description: string; amount: number; hours?: number; rate?: number; type: InvoiceRowType}
// class invoices.Invoice
export interface Invoice {id: InvoiceId; projectId: Id<Project>; date: LocalDate; title: string; description: string; dueDate: LocalDate; revenueMonth: LocalDate; rows: Array<InvoiceRow>; fixedPrice: boolean; status: InvoiceStatus; paidAmount: number; debiKey?: string; debiId?: string; debiNumber?: string; debiState?: InvoiceDebiState; debiError?: string; debiBilled?: number; debiUnpaid?: number; updatedAt?: Instant}
// class users.AuthRole
export enum AuthRole {ADMIN = 'ADMIN', INTERNAL = 'INTERNAL', EXTERNAL = 'EXTERNAL', CUSTOMER = 'CUSTOMER'}
// class users.User
export interface User {firstName: string; lastName: string; email: Email; authRole: AuthRole; avatarUrl?: URI; createdAt: Instant; updatedAt?: Instant; phone?: Phone; id: Id<User>; isInternal: boolean; isAdmin: boolean; isCustomer: boolean; isExternal: boolean; name: string}
// class timeentries.TimeEntry
export interface TimeEntry {projectId: Id<Project>; userId: Id<User>; invoiceId?: InvoiceId; date: LocalDate; hours: number; hourlyRate: number; role: ProjectMemberRole; storyIds: Array<string>; description?: string; activity: string; id: Id<TimeEntry>}
// class invoices.InvoiceCreateRequest
export interface InvoiceCreateRequest {date: LocalDate; timeEntryIds: Array<Id<TimeEntry>>; title: string; description: string; dueDate: LocalDate; revenueMonth: LocalDate; rows: Array<InvoiceRow>; fixedPrice: boolean}
// class invoices.InvoiceDetails
export interface InvoiceDetails {invoice: Invoice; customer: Customer; creator: User; projectName: string; vat: number}
// class invoices.InvoiceUpdateRequest
export interface InvoiceUpdateRequest {id: InvoiceId; date: LocalDate; title: string; description: string; dueDate: LocalDate; revenueMonth: LocalDate; rows: Array<InvoiceRow>}
// class invoices.InvoiceView
export interface InvoiceView {invoice: Invoice; creatorName: string; customerName: string; projectName: string; vat: number}
// class invoices.InvoiceWithIds
export interface InvoiceWithIds {invoice: Invoice; customerId: Id<Customer>; creatorId: Id<User>}
// class locations.CountryCode
export type CountryCode = string
// class locations.CountryConfig
export interface CountryConfig {phoneAreaCode: string}
// class mcp.McpRoutes$ListedProject
export interface McpRoutesListedProject {id: Id<Project>; name: string; customerName?: string; activities: Array<string>; storyTrackerId?: number}
// class mcp.McpRoutes$ListedTimeEntry
export interface McpRoutesListedTimeEntry {id: Id<TimeEntry>; projectId: Id<Project>; projectName?: string; date: LocalDate; hours: number; activity: string; description?: string; storyIds: Array<string>; invoiced: boolean}
// class projects.MonthlyStats
export interface MonthlyStats {billedHours: number; unbilledHours: number; billedRevenue: number; unbilledRevenue: number; workValue: number; unpaidRevenue: number}
// class projects.ProjectMember
export interface ProjectMember {projectId: Id<Project>; userId: Id<User>; role: ProjectMemberRole; updatedAt?: Instant; createdAt: Instant; status: Status; id: Id<ProjectMember>}
// class projects.ProjectMemberRequest
export interface ProjectMemberRequest {email: Email; firstName?: string; lastName?: string; role: ProjectMemberRole}
// class projects.ProjectMemberUser
export interface ProjectMemberUser {member: ProjectMember; user: User}
// class projects.ProjectView
export interface ProjectView {project: Project; stats: Record<LocalDate, MonthlyStats>}
// class timeentries.InvoiceRef
export interface InvoiceRef {number?: string; status: InvoiceStatus; debiId?: string; debiState?: InvoiceDebiState}
// class timeentries.TimeEntryView
export interface TimeEntryView {entry: TimeEntry; customerName: string; projectName: string; userName: string; invoice?: InvoiceRef}
// class timeentries.UpdateHourlyRatesRequest
export interface UpdateHourlyRatesRequest {rate: number; timeEntryIds: Array<Id<TimeEntry>>}

// klite.Id
export type Id<T> = string & {_of?: T}
// java.time.LocalDate
export type LocalDate = `${number}-${number}-${number}`
// java.time.Instant
export type Instant = `${number}-${number}-${number}T${number}:${number}:${number}Z`
// java.net.URI
export type URI = `${string}://${string}`
// klite.Email
export type Email = `${string}@${string}`
// klite.Phone
export type Phone = `+${number}`
