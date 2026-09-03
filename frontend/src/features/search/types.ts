export type SearchResultType =
  | 'PRODUCT'
  | 'CUSTOMER'
  | 'SUPPLIER'
  | 'SALES_ORDER'
  | 'PURCHASE_ORDER'
  | 'PRODUCTION_ORDER'
  | 'INVOICE'
  | 'EMPLOYEE'

export interface SearchResultResponse {
  type: SearchResultType
  id: string
  label: string
  sublabel: string
  url: string
}
