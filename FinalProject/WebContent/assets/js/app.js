/* MSME Pulse v1.0 Client-Side Interactions (jQuery 3.7.1) */
(function ($) {
  'use strict';

  function initNavToggle() {
    $('#nav-toggle-btn').on('click', function () {
      var $nav = $('#primary-nav');
      var isOpen = $nav.toggleClass('open').hasClass('open');
      $(this).attr('aria-expanded', isOpen ? 'true' : 'false');
    });
  }

  /* Sync aria-invalid with :user-invalid (Modern Web Guidance accessible validation) */
  function initAccessibleValidation() {
    var supportsUserInvalid = window.CSS && CSS.supports && CSS.supports('selector(:user-invalid)');
    var announcer = document.createElement('div');
    announcer.setAttribute('aria-live', 'polite');
    announcer.className = 'visually-hidden';
    document.body.appendChild(announcer);

    var announceTimer = null;

    function syncField(el, announce) {
      if (!el || !el.matches || !el.matches('input, select, textarea')) return;
      var invalid = supportsUserInvalid ? el.matches(':user-invalid') : !el.validity.valid;
      if (!supportsUserInvalid) {
        el.classList.toggle('user-invalid-fallback', invalid);
        el.classList.toggle('user-valid-fallback', !invalid);
      }
      el.setAttribute('aria-invalid', invalid ? 'true' : 'false');

      var errId = el.getAttribute('data-error');
      if (errId) {
        var ids = (el.getAttribute('aria-describedby') || '')
          .split(/\s+/)
          .filter(function (id) { return id && id !== errId; });
        if (invalid) ids.push(errId);
        if (ids.length) el.setAttribute('aria-describedby', ids.join(' '));
        else el.removeAttribute('aria-describedby');

        if (invalid && announce) {
          var errEl = document.getElementById(errId);
          if (errEl) {
            clearTimeout(announceTimer);
            announcer.textContent = '';
            announceTimer = setTimeout(function () {
              announcer.textContent = errEl.textContent.trim();
            }, 350);
          }
        }
      }
    }

    $('input, select, textarea').each(function () {
      if (!this.hasAttribute('aria-invalid')) {
        this.setAttribute('aria-invalid', 'false');
      }
    });

    document.addEventListener('blur', function (e) { syncField(e.target, true); }, true);
    document.addEventListener('change', function (e) { syncField(e.target, true); }, true);
    document.addEventListener('input', function (e) {
      if (e.target && e.target.getAttribute && e.target.getAttribute('aria-invalid') === 'true') {
        syncField(e.target, false);
      }
    }, true);
    document.addEventListener('invalid', function (e) { syncField(e.target, false); }, true);
  }

  /* Registration & Reset Password confirm-password check */
  function initRegisterValidation() {
    var $form = $('#register-form, #reset-password-form');
    if (!$form.length) return;
    $form.on('submit', function (e) {
      var pwd = $('#password').val() || '';
      var confirmPwd = $('#confirmPassword').val() || '';
      if (pwd !== confirmPwd) {
        e.preventDefault();
        $('#confirmPassword')[0].setCustomValidity('Passwords do not match.');
        $('#confirmPassword-error').text('Passwords do not match.').addClass('visible');
        $('#confirmPassword').focus();
      } else {
        $('#confirmPassword')[0].setCustomValidity('');
        $('#confirmPassword-error').removeClass('visible');
      }
    });
    $('#confirmPassword, #password').on('input', function () {
      if ($('#confirmPassword')[0]) {
        $('#confirmPassword')[0].setCustomValidity('');
        $('#confirmPassword-error').removeClass('visible');
      }
    });
  }

  /* Confirmation prompt on state-changing buttons */
  function initConfirmActions() {
    $(document).on('click', '[data-confirm]', function (e) {
      var msg = $(this).attr('data-confirm');
      if (msg && !window.confirm(msg)) {
        e.preventDefault();
      }
    });
  }

  /* Sale Form: Dynamic line items + live subtotal + advisory AJAX /api/stock-check */
  function initSaleForm() {
    var $form = $('#sale-form');
    if (!$form.length) return;
    var ctx = $form.attr('data-context') || '';

    function recalcSaleTotals() {
      var grand = 0;
      $('#sale-lines-body tr.line-row').each(function () {
        var $row = $(this);
        var price = parseFloat($row.find('.sale-product-select option:selected').attr('data-price')) || 0;
        var qty = parseInt($row.find('.sale-qty-input').val(), 10) || 0;
        var lineTotal = qty > 0 ? price * qty : 0;
        $row.find('.line-unit-price').text('\u20B9' + price.toFixed(2));
        $row.find('.line-total').text('\u20B9' + lineTotal.toFixed(2));
        grand += lineTotal;
      });
      $('#sale-grand-total').text('\u20B9' + grand.toFixed(2));
    }

    function runStockCheck($row) {
      var productId = $row.find('.sale-product-select').val();
      var qty = parseInt($row.find('.sale-qty-input').val(), 10);
      var $status = $row.find('.stock-status');

      if (!productId || !qty || qty <= 0) {
        $status.text('').removeClass('ok bad');
        return;
      }

      $.ajax({
        url: ctx + '/api/stock-check',
        method: 'GET',
        dataType: 'json',
        data: { productId: productId, qty: qty },
        success: function (data) {
          if (data.sufficient) {
            $status
              .text('Available: ' + data.availableStock + ' in stock (OK)')
              .removeClass('bad').addClass('ok');
          } else {
            $status
              .text('Insufficient stock: only ' + data.availableStock + ' available')
              .removeClass('ok').addClass('bad');
          }
        },
        error: function () {
          $status.text('Unable to verify stock right now').removeClass('ok').addClass('bad');
        }
      });
    }

    $('#sale-lines-body').on('change input', '.sale-product-select, .sale-qty-input', function () {
      var $row = $(this).closest('tr.line-row');
      recalcSaleTotals();
      runStockCheck($row);
    });

    $('#add-sale-line').on('click', function () {
      var $first = $('#sale-lines-body tr.line-row:first');
      var $clone = $first.clone();
      $clone.find('select').val('');
      $clone.find('input.sale-qty-input').val('1');
      $clone.find('.line-unit-price').text('\u20B90.00');
      $clone.find('.line-total').text('\u20B90.00');
      $clone.find('.stock-status').text('').removeClass('ok bad');
      $('#sale-lines-body').append($clone);
      recalcSaleTotals();
    });

    $('#sale-lines-body').on('click', '.remove-line-btn', function () {
      if ($('#sale-lines-body tr.line-row').length > 1) {
        $(this).closest('tr.line-row').remove();
        recalcSaleTotals();
      }
    });

    $form.on('submit', function (e) {
      var validLines = 0;
      var hasError = false;
      $('#sale-lines-body tr.line-row').each(function () {
        var pid = $(this).find('.sale-product-select').val();
        var qty = parseInt($(this).find('.sale-qty-input').val(), 10);
        if (pid) {
          if (!qty || qty <= 0) {
            hasError = true;
          } else {
            validLines++;
          }
        }
      });
      if (validLines === 0 || hasError) {
        e.preventDefault();
        $('#sale-client-error')
          .text('Please select at least one active product with a positive quantity.')
          .show();
      } else {
        $('#sale-client-error').hide();
      }
    });

    recalcSaleTotals();
  }

  /* Purchase Form: Dynamic line items + default purchase price + live total */
  function initPurchaseForm() {
    var $form = $('#purchase-form');
    if (!$form.length) return;

    function recalcPurchaseTotals() {
      var grand = 0;
      $('#purchase-lines-body tr.line-row').each(function () {
        var $row = $(this);
        var qty = parseInt($row.find('.purchase-qty-input').val(), 10) || 0;
        var cost = parseFloat($row.find('.purchase-cost-input').val()) || 0;
        var lineTotal = qty > 0 && cost >= 0 ? qty * cost : 0;
        $row.find('.line-total').text('\u20B9' + lineTotal.toFixed(2));
        grand += lineTotal;
      });
      $('#purchase-grand-total').text('\u20B9' + grand.toFixed(2));
    }

    $('#purchase-lines-body').on('change', '.purchase-product-select', function () {
      var $row = $(this).closest('tr.line-row');
      var defaultCost = $(this).find('option:selected').attr('data-cost');
      if (defaultCost) {
        $row.find('.purchase-cost-input').val(defaultCost);
      }
      recalcPurchaseTotals();
    });

    $('#purchase-lines-body').on('input change', '.purchase-qty-input, .purchase-cost-input', recalcPurchaseTotals);

    $('#add-purchase-line').on('click', function () {
      var $first = $('#purchase-lines-body tr.line-row:first');
      var $clone = $first.clone();
      $clone.find('select').val('');
      $clone.find('.purchase-qty-input').val('10');
      $clone.find('.purchase-cost-input').val('');
      $clone.find('.line-total').text('\u20B90.00');
      $('#purchase-lines-body').append($clone);
      recalcPurchaseTotals();
    });

    $('#purchase-lines-body').on('click', '.remove-line-btn', function () {
      if ($('#purchase-lines-body tr.line-row').length > 1) {
        $(this).closest('tr.line-row').remove();
        recalcPurchaseTotals();
      }
    });

    recalcPurchaseTotals();
  }

  $(function () {
    initNavToggle();
    initAccessibleValidation();
    initRegisterValidation();
    initConfirmActions();
    initSaleForm();
    initPurchaseForm();
  });
})(jQuery);
