// Mermaid calls selection.transition() when the mouse leaves a diagram node, but the bundler
// drops the module that adds this method, which crashes the page. Load it explicitly.
import 'd3-transition';
