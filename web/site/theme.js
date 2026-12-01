// Se carga en <head> sin defer para aplicar el tema guardado antes de pintar y evitar el destello.
// Sin preferencia guardada, el CSS sigue al sistema (prefers-color-scheme).
(function () {
  var root = document.documentElement;
  root.classList.add('js');
  var saved = null;
  try { saved = window.localStorage.getItem('mace-tema'); } catch (e) { saved = null; }
  if (saved === 'claro') root.setAttribute('data-theme', 'light');
  if (saved === 'oscuro') root.setAttribute('data-theme', 'dark');
})();
