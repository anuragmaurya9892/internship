/**
 * Client-side interactivity using jQuery 3.7.1:
 *  1. Accessible form validation with ARIA sync & live password checklist
 *  2. AJAX live seat availability check (/api/seats)
 *  3. Native <dialog> modal wiring (Enroll, Drop, Admin Add/Edit/Delete)
 *  4. Dynamic UI effects (alerts, tab transitions, live table filtering, show/hide password)
 */
(function ($) {
  'use strict';
  if (!$) return;

  $(function () {
    const contextPath = $('body').data('context-path') || '';

    /* ====================================================================
       1. Accessible Polite Live Region + :user-invalid ARIA Sync
       ==================================================================== */
    const announcer = document.createElement('div');
    announcer.setAttribute('aria-live', 'polite');
    announcer.classList.add('visually-hidden');
    document.body.append(announcer);

    let announceTimer;
    const flagged = new WeakSet();
    const announced = new WeakSet();

    function linkError(el, shown) {
      const errorId = el.dataset.error;
      if (!errorId) return;
      const ids = (el.getAttribute('aria-describedby') || '')
        .split(/\s+/)
        .filter((id) => id && id !== errorId);
      if (shown) ids.push(errorId);
      if (ids.length) {
        el.setAttribute('aria-describedby', ids.join(' '));
      } else {
        el.removeAttribute('aria-describedby');
      }
    }

    function announceFieldError(el) {
      const errorEl = el.dataset.error ? document.getElementById(el.dataset.error) : null;
      if (!errorEl) return;
      const labelText = el.labels && el.labels[0] ? el.labels[0].textContent.trim() + ': ' : '';
      clearTimeout(announceTimer);
      announcer.textContent = '';
      announceTimer = setTimeout(() => {
        announcer.textContent = labelText + errorEl.textContent.replace(/\s+/g, ' ').trim();
      }, 350);
    }

    function syncAria(el, shouldAnnounce) {
      if (!el || !el.matches || !el.matches('input, select, textarea')) return;
      const supportsUserInvalid = CSS.supports('selector(:user-invalid)');
      const invalid = supportsUserInvalid
        ? el.matches(':user-invalid') || el.classList.contains('user-invalid-fallback')
        : el.classList.contains('user-invalid-fallback');

      if (invalid) {
        if (shouldAnnounce && !announced.has(el)) {
          announceFieldError(el);
          announced.add(el);
        }
        el.setAttribute('aria-invalid', 'true');
        linkError(el, true);
        flagged.add(el);
      } else if (flagged.has(el) || el.getAttribute('aria-invalid') !== 'true') {
        el.setAttribute('aria-invalid', 'false');
        linkError(el, false);
        flagged.delete(el);
        announced.delete(el);
      }
    }

    document.querySelectorAll('input, select, textarea').forEach((el) => syncAria(el, false));
    document.addEventListener('blur', (e) => syncAria(e.target, true), true);
    document.addEventListener('input', (e) => {
      if (e.target.hasAttribute && e.target.hasAttribute('aria-invalid')) {
        syncAria(e.target, false);
      }
    });
    document.addEventListener(
      'invalid',
      (e) => {
        announced.add(e.target);
        syncAria(e.target, false);
      },
      true
    );

    function setFieldValidity($input, isValid, customMessage) {
      const el = $input.get(0);
      if (!el) return;
      const $field = $input.closest('.field');
      const $err = $field.find('.error-msg');
      if (customMessage && $err.length) {
        $err.html('<span role="img" aria-label="Error">&#9888;</span> ' + customMessage);
      }
      if (isValid) {
        el.setCustomValidity('');
        $input.removeClass('user-invalid-fallback').addClass('user-valid-fallback');
        $field.removeClass('has-error');
      } else {
        el.setCustomValidity(customMessage || 'Invalid value');
        $input.addClass('user-invalid-fallback').removeClass('user-valid-fallback');
        $field.addClass('has-error');
      }
      syncAria(el, !isValid);
    }

    /* ====================================================================
       2. Dynamic UI Effects: Flash Alerts & Show/Hide Password
       ==================================================================== */
    $('.alert[data-autodismiss="true"]').each(function () {
      const $alert = $(this);
      setTimeout(() => {
        $alert.slideUp(300, function () {
          $(this).remove();
        });
      }, 6000);
    });

    $(document).on('click', '.alert-close', function () {
      $(this).closest('.alert').slideUp(220, function () {
        $(this).remove();
      });
    });

    $(document).on('click', '.toggle-password-btn', function () {
      const $btn = $(this);
      const targetId = $btn.data('target');
      const $input = $('#' + targetId);
      const isPassword = $input.attr('type') === 'password';
      $input.attr('type', isPassword ? 'text' : 'password');
      $btn.text(isPassword ? 'Hide' : 'Show').attr('aria-pressed', String(isPassword));
    });

    // Quick-fill demo credentials buttons on Login page
    $(document).on('click', '.js-fill-demo', function () {
      $('#login-email').val($(this).data('email')).trigger('input');
      $('#login-password').val($(this).data('password')).trigger('input');
      $('#login-email').focus();
    });

    /* ====================================================================
       3. jQuery Form Validation (Register, Login, Course Modal)
       ==================================================================== */
    const emailRegex = /^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/;
    const mobileRegex = /^[6-9]\d{9}$/;
    const passwordRegex = /^(?=.*\d)(?=.*[a-z])(?=.*[A-Z])(?=.*[\W_]).{8,64}$/;

    // Live password requirement checklist on registration page
    $('#reg-password').on('input', function () {
      const val = $(this).val();
      $('#rule-len').toggleClass('met', val.length >= 8);
      $('#rule-upper').toggleClass('met', /[A-Z]/.test(val));
      $('#rule-lower').toggleClass('met', /[a-z]/.test(val));
      $('#rule-num').toggleClass('met', /\d/.test(val));
      $('#rule-special').toggleClass('met', /[\W_]/.test(val));
      if ($(this).hasClass('user-invalid-fallback')) {
        validateRegisterField($(this));
      }
    });

    function validateRegisterField($input) {
      const id = $input.attr('id');
      const val = ($input.val() || '').trim();
      if (id === 'reg-name') {
        const ok = val.length >= 2 && val.length <= 100 && /^[\p{L}][\p{L}\s.'-]{1,99}$/u.test(val);
        setFieldValidity($input, ok, 'Enter your full name (2–100 letters).');
        return ok;
      }
      if (id === 'reg-email') {
        const ok = emailRegex.test(val);
        setFieldValidity($input, ok, 'Enter a valid email address (e.g., you@college.edu).');
        return ok;
      }
      if (id === 'reg-mobile') {
        const cleaned = val.replace(/[\s-]/g, '');
        const ok = mobileRegex.test(cleaned);
        setFieldValidity($input, ok, 'Enter a valid 10-digit mobile number starting with 6–9.');
        return ok;
      }
      if (id === 'reg-password') {
        const raw = $input.val() || '';
        const ok = passwordRegex.test(raw);
        setFieldValidity($input, ok, 'Password must meet all requirements listed above.');
        return ok;
      }
      return true;
    }

    $('#register-form input').on('blur', function () {
      if ($(this).val().length > 0) {
        validateRegisterField($(this));
      }
    });

    $('#register-form').on('submit', function (e) {
      let allValid = true;
      let firstInvalid = null;
      $(this)
        .find('input')
        .each(function () {
          const ok = validateRegisterField($(this));
          if (!ok && !firstInvalid) {
            firstInvalid = this;
          }
          allValid = allValid && ok;
        });

      if (!allValid) {
        e.preventDefault();
        if (firstInvalid) firstInvalid.focus();
      }
    });

    // Login form jQuery validation
    $('#login-form').on('submit', function (e) {
      const $email = $('#login-email');
      const $password = $('#login-password');
      const emailOk = emailRegex.test(($email.val() || '').trim());
      const passOk = ($password.val() || '').length > 0;

      setFieldValidity($email, emailOk, 'Enter a valid email address.');
      setFieldValidity($password, passOk, 'Please enter your password.');

      if (!emailOk || !passOk) {
        e.preventDefault();
        (!emailOk ? $email : $password).focus();
      }
    });

    // Forgot Password form jQuery validation
    $('#forgot-password-form').on('submit', function (e) {
      const $email = $('#forgot-email');
      const emailOk = emailRegex.test(($email.val() || '').trim());
      setFieldValidity($email, emailOk, 'Enter a valid email address.');
      if (!emailOk) {
        e.preventDefault();
        $email.focus();
      }
    });

    // Reset Password live checklist & confirmation validation
    $('#reset-password').on('input', function () {
      const val = $(this).val() || '';
      $('#reset-rule-len').toggleClass('met', val.length >= 8);
      $('#reset-rule-upper').toggleClass('met', /[A-Z]/.test(val));
      $('#reset-rule-lower').toggleClass('met', /[a-z]/.test(val));
      $('#reset-rule-num').toggleClass('met', /\d/.test(val));
      $('#reset-rule-special').toggleClass('met', /[\W_]/.test(val));
      if ($(this).hasClass('user-invalid-fallback')) {
        setFieldValidity($(this), passwordRegex.test(val), 'Password must meet all requirements listed above.');
      }
      const $confirm = $('#reset-confirm-password');
      if (($confirm.val() || '').length > 0) {
        setFieldValidity($confirm, $confirm.val() === val, 'Passwords do not match.');
      }
    });

    $('#reset-confirm-password').on('input blur', function () {
      const confirmVal = $(this).val() || '';
      if (confirmVal.length > 0 || $(this).hasClass('user-invalid-fallback')) {
        const match = confirmVal === ($('#reset-password').val() || '');
        setFieldValidity($(this), match, 'Passwords do not match.');
      }
    });

    $('#reset-password-form').on('submit', function (e) {
      const $password = $('#reset-password');
      const $confirm = $('#reset-confirm-password');
      const rawPass = $password.val() || '';
      const rawConfirm = $confirm.val() || '';

      const passOk = passwordRegex.test(rawPass);
      const confirmOk = rawConfirm.length > 0 && rawConfirm === rawPass;

      setFieldValidity($password, passOk, 'Password must meet all requirements listed above.');
      setFieldValidity($confirm, confirmOk, 'Passwords do not match.');

      if (!passOk || !confirmOk) {
        e.preventDefault();
        (!passOk ? $password : $confirm).focus();
      }
    });

    // Admin Course Add/Edit modal jQuery validation
    $('#course-modal-form').on('submit', function (e) {
      const $name = $('#course-name');
      const $inst = $('#course-instructor');
      const $dur = $('#course-duration');
      const $seats = $('#course-seats');

      const nameOk = ($name.val() || '').trim().length >= 2;
      const instOk = ($inst.val() || '').trim().length >= 2;
      const durOk = ($dur.val() || '').trim().length >= 2;
      const seatNum = parseInt($seats.val(), 10);
      const seatsOk = !Number.isNaN(seatNum) && seatNum >= 1 && seatNum <= 500;

      setFieldValidity($name, nameOk, 'Course name must be at least 2 characters.');
      setFieldValidity($inst, instOk, 'Instructor name must be at least 2 characters.');
      setFieldValidity($dur, durOk, 'Duration is required (e.g., 6 Weeks).');
      setFieldValidity($seats, seatsOk, 'Total seats must be a number between 1 and 500.');

      if (!(nameOk && instOk && durOk && seatsOk)) {
        e.preventDefault();
      }
    });

    /* ====================================================================
       4. AJAX Live Seat Availability Check (/api/seats)
       ==================================================================== */
    function renderSeatBadge($row, data) {
      const $badge = $row.find('.js-seat-badge');
      const $enrollBtn = $row.find('.js-open-enroll');

      $badge.removeClass('badge-available badge-limited badge-full badge-enrolled');

      if (data.status === 'FULL') {
        $badge.addClass('badge-full').text('Full (0 / ' + data.totalSeats + ')');
        if ($enrollBtn.length) {
          $enrollBtn.prop('disabled', true).text('Course Full');
        }
      } else if (data.status === 'LIMITED') {
        $badge
          .addClass('badge-limited')
          .text(data.availableSeats + ' / ' + data.totalSeats + ' left');
      } else {
        $badge
          .addClass('badge-available')
          .text(data.availableSeats + ' / ' + data.totalSeats + ' seats');
      }

      $row.addClass('row-pulse');
      setTimeout(() => $row.removeClass('row-pulse'), 700);
    }

    $(document).on('click', '.js-check-seats', function () {
      const $btn = $(this);
      const courseId = $btn.data('course-id');
      const $row = $btn.closest('tr');
      const originalText = $btn.text();

      $btn.prop('disabled', true).text('Checking...');

      $.ajax({
        url: contextPath + '/api/seats',
        method: 'GET',
        data: { courseId: courseId },
        dataType: 'json',
      })
        .done(function (data) {
          renderSeatBadge($row, data);
          announcer.textContent =
            data.courseName + ': ' + data.availableSeats + ' of ' + data.totalSeats + ' seats available.';
        })
        .fail(function (xhr) {
          const msg =
            (xhr.responseJSON && xhr.responseJSON.error) || 'Could not refresh seat count.';
          alert(msg);
        })
        .always(function () {
          $btn.prop('disabled', false).text(originalText);
        });
    });

    /* ====================================================================
       5. Native <dialog> Modals (Light-Dismiss Fallback + Action Wiring)
       ==================================================================== */
    if (typeof HTMLDialogElement !== 'undefined' && !('closedBy' in HTMLDialogElement.prototype)) {
      const isOutside = (e, dialog) => {
        const r = dialog.getBoundingClientRect();
        return e.clientX < r.left || e.clientX > r.right || e.clientY < r.top || e.clientY > r.bottom;
      };
      document.querySelectorAll('dialog[closedby="any"]').forEach((dialog) => {
        let pressedOutside = false;
        dialog.addEventListener('pointerdown', (e) => {
          pressedOutside = isOutside(e, dialog);
        });
        dialog.addEventListener('pointerup', (e) => {
          if (pressedOutside && isOutside(e, dialog)) dialog.close();
        });
      });
    }

    document.querySelectorAll('dialog').forEach((dialog) => {
      dialog.addEventListener('close', () => {
        dialog.returnValue = '';
      });
    });

    $(document).on('click', '.js-close-dialog', function () {
      const dialog = $(this).closest('dialog').get(0);
      if (dialog) dialog.close('cancel');
    });

    // Student Enroll Modal with automatic live AJAX seat check
    $(document).on('click', '.js-open-enroll', function () {
      const dialog = document.getElementById('enroll-dialog');
      if (!dialog) return;

      const courseId = $(this).data('course-id');
      const courseName = $(this).data('course-name');
      const instructor = $(this).data('course-instructor');
      const duration = $(this).data('course-duration');

      $('#enroll-course-id').val(courseId);
      $('#enroll-course-summary').text(courseName + ' — ' + instructor + ' (' + duration + ')');
      $('#enroll-live-status').text('Checking live seat availability...');
      $('#enroll-confirm-btn').prop('disabled', true);

      dialog.showModal();

      $.ajax({
        url: contextPath + '/api/seats',
        method: 'GET',
        data: { courseId: courseId },
        dataType: 'json',
      })
        .done(function (data) {
          if (data.alreadyRegistered) {
            $('#enroll-live-status').html(
              '<strong>Already Registered:</strong> You are already enrolled in this course.'
            );
            $('#enroll-confirm-btn').prop('disabled', true);
          } else if (data.availableSeats <= 0) {
            $('#enroll-live-status').html(
              '<strong>Course Full:</strong> 0 of ' + data.totalSeats + ' seats remaining.'
            );
            $('#enroll-confirm-btn').prop('disabled', true);
          } else {
            $('#enroll-live-status').html(
              '<strong>Live Seat Check Passed:</strong> ' +
                data.availableSeats +
                ' of ' +
                data.totalSeats +
                ' seats available.'
            );
            $('#enroll-confirm-btn').prop('disabled', false);
          }
        })
        .fail(function () {
          $('#enroll-live-status').text(
            'Could not verify live seats right now. The server will still verify seats atomically on submit.'
          );
          $('#enroll-confirm-btn').prop('disabled', false);
        });
    });

    // Student Drop Course Confirmation Modal
    $(document).on('click', '.js-open-drop', function () {
      const dialog = document.getElementById('drop-dialog');
      if (!dialog) return;
      $('#drop-course-id').val($(this).data('course-id'));
      $('#drop-course-name').text($(this).data('course-name'));
      dialog.showModal();
    });

    // Admin Add Course Modal
    $(document).on('click', '#btn-add-course', function () {
      const dialog = document.getElementById('course-dialog');
      if (!dialog) return;
      $('#course-dialog-title').text('Add New Course');
      $('#course-form-action').val('add');
      $('#course-id').val('');
      $('#course-name, #course-instructor, #course-duration, #course-seats')
        .val('')
        .removeClass('user-invalid-fallback user-valid-fallback');
      $('#course-modal-form .field').removeClass('has-error');
      $('#course-submit-btn').text('Create Course');
      dialog.showModal();
    });

    // Admin Edit Course Modal
    $(document).on('click', '.js-edit-course', function () {
      const dialog = document.getElementById('course-dialog');
      if (!dialog) return;
      $('#course-dialog-title').text('Update Course');
      $('#course-form-action').val('update');
      $('#course-id').val($(this).data('id'));
      $('#course-name').val($(this).data('name'));
      $('#course-instructor').val($(this).data('instructor'));
      $('#course-duration').val($(this).data('duration'));
      $('#course-seats').val($(this).data('total-seats'));
      $('#course-modal-form .field').removeClass('has-error');
      $('#course-modal-form input').removeClass('user-invalid-fallback user-valid-fallback');
      $('#course-submit-btn').text('Save Changes');
      dialog.showModal();
    });

    // Admin Delete Course Confirmation Modal
    $(document).on('click', '.js-delete-course', function () {
      const dialog = document.getElementById('delete-course-dialog');
      if (!dialog) return;
      $('#delete-course-id').val($(this).data('id'));
      $('#delete-course-name').text($(this).data('name'));
      dialog.showModal();
    });

    /* ====================================================================
       6. Admin Dashboard Tabs & Live jQuery Table Filtering
       ==================================================================== */
    $('.tab-btn').on('click', function () {
      const target = $(this).data('tab');
      $('.tab-btn').removeClass('active').attr('aria-selected', 'false');
      $(this).addClass('active').attr('aria-selected', 'true');

      $('.tab-panel').hide().removeClass('active');
      $('#' + target).fadeIn(180).addClass('active');
    });

    $(document).on('input', '.js-table-filter', function () {
      const query = ($(this).val() || '').trim().toLowerCase();
      const targetTable = $(this).data('target');
      $(targetTable + ' tbody tr').each(function () {
        const text = $(this).text().toLowerCase();
        $(this).toggle(text.indexOf(query) !== -1);
      });
    });
  });
})(window.jQuery);
