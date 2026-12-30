/*
 * The DMN editor of Apache KIE in the dialog RuleEditor. It shows the DMN of the hidden field .rule-editor-dmn.
 */
(function () {
  'use strict';

  var READY_FALLBACK_MS = 15000;
  var fallback = null;

  function part(name) {
    return document.querySelector('.' + name);
  }

  function text(name) {
    return part('rule-editor').getAttribute('data-text-' + name) || '';
  }

  function open() {
    var container = part('rule-editor-container');
    if (!container) {
      part('rule-editor-loading').hidden = true; // nothing to show: the dialog says why
      return;
    }
    if (!window.DmnEditor) {
      problem(text('not-loaded'));
      return;
    }
    // in case the editor frame never reports ready
    fallback = setTimeout(ready, READY_FALLBACK_MS);
    window.DmnEditor.open({
      container: container,
      initialContent: Promise.resolve(part('rule-editor-dmn').value),
      initialFileNormalizedPosixPathRelativeToTheWorkspaceRoot: part('rule-editor').getAttribute('data-model') + '.dmn',
      readOnly: true,
      onError: function () {
        problem(text('cannot-open'));
      }
    });
  }

  function ready() {
    clearTimeout(fallback);
    var loading = part('rule-editor-loading');
    if (!loading.classList.contains('text-red-600')) {
      loading.hidden = true;
    }
  }

  function problem(message) {
    clearTimeout(fallback);
    var loading = part('rule-editor-loading');
    loading.textContent = message;
    loading.classList.replace('text-color-secondary', 'text-red-600');
    loading.hidden = false;
  }

  window.addEventListener('message', function (event) {
    var frame = document.querySelector('.rule-editor-container iframe');
    if (frame && event.source === frame.contentWindow && event.data && event.data.type === 'kogitoEditor_ready') {
      ready();
    }
  });

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', open);
  } else {
    open();
  }
})();
