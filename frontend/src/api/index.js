// Unique point d'entree des appels au back : les pages n'importent que `api`.
// VITE_API_MOCK=true npm run dev  ->  donnees simulees, sans back.
import * as http from './http.js'
import * as mock from './mock.js'

export const api = import.meta.env.VITE_API_MOCK === 'true' ? mock : http
