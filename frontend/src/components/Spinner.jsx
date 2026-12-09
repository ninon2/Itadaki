/** Indicateur de chargement. `label` est lu par les lecteurs d'ecran. */
export default function Spinner({ label = 'Chargement' }) {
  return <span className="spinner" role="img" aria-label={label} />
}
