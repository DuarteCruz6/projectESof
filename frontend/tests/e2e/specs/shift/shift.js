describe('Shift', () => {
  beforeEach(() => {
    cy.deleteAllButArs();
    cy.createDemoEntities();
  });

  afterEach(() => {
    cy.deleteAllButArs();
  });

  it('create shift', () => {
    const ACTIVITY_NAME = 'Elderly Assistance';
    const REGION = 'Lisbon';
    const NUMBER = '5';
    const DESCRIPTION = 'Play card games with elderly over 80';

    const LOCATION = 'Lisbon City Centre Hall';
    const PARTICIPANTS_LIMIT = '3';

    cy.demoMemberLogin();

    cy.intercept('POST', '/activities').as('createActivity');
    cy.intercept('GET', '/users/*/getInstitution').as('getInstitution');
    cy.intercept('GET', '/themes/availableThemes').as('availableThemes');

    cy.get('[data-cy="institution"]').click();
    cy.get('[data-cy="activities"]').click();
    cy.wait('@getInstitution');

    cy.get('[data-cy="newActivity"]').click();
    cy.wait('@availableThemes');

    cy.get('[data-cy="nameInput"]').type(ACTIVITY_NAME);
    cy.get('[data-cy="regionInput"]').type(REGION);
    cy.get('[data-cy="participantsNumberInput"]').type(NUMBER);
    cy.get('[data-cy="descriptionInput"]').type(DESCRIPTION);

    cy.get('#applicationDeadlineInput-input').click();
    cy.get('#applicationDeadlineInput-wrapper.date-time-picker').find('.datepicker-day-text').eq(0).click({force: true});
    cy.get('#startingDateInput-input').click();
    cy.get('#startingDateInput-wrapper.date-time-picker').find('.datepicker-day-text').eq(1).click({force: true});
    cy.get('#endingDateInput-input').click();
    cy.get('#endingDateInput-wrapper.date-time-picker').find('.datepicker-day-text').eq(2).click({force: true});

    cy.get('[data-cy="saveActivity"]').click();
    cy.wait('@createActivity');

    cy.get('[data-cy="memberActivitiesTable"] tbody tr').should('have.length', 1);

    cy.intercept('GET', '/activities/*/shifts').as('getShifts');
    cy.intercept('POST', '/activities/*/shift').as('createShift');

    cy.get('[data-cy="manageShiftsButton"]').first().click();
    cy.wait('@getShifts');

    cy.get('[data-cy="newShiftButton"]').click();

    cy.get('[data-cy="locationInput"]').type(LOCATION);

    cy.get('#startTimeInput-input').click();
    cy.get('#startTimeInput-wrapper.date-time-picker')
      .find('.datepicker-day-text')
      .eq(1)
      .click({ force: true });

    cy.get('#endTimeInput-input').click();
    cy.get('#endTimeInput-wrapper.date-time-picker')
      .find('.datepicker-day-text')
      .eq(2)
      .click({ force: true });

    cy.get('[data-cy="participantsLimitInput"]').type(PARTICIPANTS_LIMIT);

    cy.get('[data-cy="saveShiftButton"]').click();
    cy.wait('@createShift');

    cy.get('[data-cy="shiftsTable"] tbody tr')
      .should('have.length', 1)
      .eq(0)
      .children()
      .should('have.length', 4);
      
    cy.get('[data-cy="shiftsTable"] tbody tr')
      .eq(0).children().eq(0).invoke('text').should('not.be.empty');

    cy.get('[data-cy="shiftsTable"] tbody tr')
      .eq(0).children().eq(1).invoke('text').should('not.be.empty');

    cy.get('[data-cy="shiftsTable"] tbody tr')
      .eq(0).children().eq(2).should('contain', PARTICIPANTS_LIMIT);

    cy.get('[data-cy="shiftsTable"] tbody tr')
      .eq(0).children().eq(3).should('contain', LOCATION);

    cy.logout();
  });

  it('save button is disabled when location length is invalid', () => {
    const ACTIVITY_NAME = 'Elderly Assistance';
    const REGION = 'Lisbon';
    const NUMBER = '5';
    const DESCRIPTION = 'Play card games with elderly over 80';

    const SHORT_LOCATION = 'Too short';
    const LONG_LOCATION = 'A'.repeat(201);
    const VALID_LOCATION = 'Lisbon City Centre Hall';
    const PARTICIPANTS_LIMIT = '3';

    cy.demoMemberLogin();

    cy.intercept('POST', '/activities').as('createActivity');
    cy.intercept('GET', '/users/*/getInstitution').as('getInstitution');
    cy.intercept('GET', '/themes/availableThemes').as('availableThemes');

    cy.get('[data-cy="institution"]').click();
    cy.get('[data-cy="activities"]').click();
    cy.wait('@getInstitution');

    cy.get('[data-cy="newActivity"]').click();
    cy.wait('@availableThemes');

    cy.get('[data-cy="nameInput"]').type(ACTIVITY_NAME);
    cy.get('[data-cy="regionInput"]').type(REGION);
    cy.get('[data-cy="participantsNumberInput"]').type(NUMBER);
    cy.get('[data-cy="descriptionInput"]').type(DESCRIPTION);

    cy.get('#applicationDeadlineInput-input').click();
    cy.get('#applicationDeadlineInput-wrapper.date-time-picker').find('.datepicker-day-text').eq(0).click({force: true});
    cy.get('#startingDateInput-input').click();
    cy.get('#startingDateInput-wrapper.date-time-picker').find('.datepicker-day-text').eq(1).click({force: true});
    cy.get('#endingDateInput-input').click();
    cy.get('#endingDateInput-wrapper.date-time-picker').find('.datepicker-day-text').eq(2).click({force: true});

    cy.get('[data-cy="saveActivity"]').click();
    cy.wait('@createActivity');

    cy.intercept('GET', '/activities/*/shifts').as('getShifts');

    cy.get('[data-cy="manageShiftsButton"]').first().click();
    cy.wait('@getShifts');

    cy.get('[data-cy="newShiftButton"]').click();

    // fill dates and participants so only location affects canSave
    cy.get('#startTimeInput-input').click();
    cy.get('#startTimeInput-wrapper.date-time-picker').find('.datepicker-day-text').eq(1).click({force: true});
    cy.get('#endTimeInput-input').click();
    cy.get('#endTimeInput-wrapper.date-time-picker').find('.datepicker-day-text').eq(2).click({force: true});
    cy.get('[data-cy="participantsLimitInput"]').type(PARTICIPANTS_LIMIT);

    // too short -> Save must be disabled
    cy.get('[data-cy="locationInput"]').type(SHORT_LOCATION);
    cy.get('[data-cy="saveShiftButton"]').should('be.disabled');

    // too long -> Save must be disabled
    cy.get('[data-cy="locationInput"]').clear().type(LONG_LOCATION);
    cy.get('[data-cy="saveShiftButton"]').should('be.disabled');

    // valid length -> Save must be enabled
    cy.get('[data-cy="locationInput"]').clear().type(VALID_LOCATION);
    cy.get('[data-cy="saveShiftButton"]').should('not.be.disabled');

    cy.logout();
  });
  
  it('new shift button is disabled when activity is suspended', () => {
    const ACTIVITY_NAME = 'Future Activity ' + Date.now();
    const REGION = 'Lisbon';
    const NUMBER = '5';
    const DESCRIPTION = 'Description for the test';
    const JUSTIFICATION = 'This is a valid suspension reason (10+ chars)';
  
    cy.demoMemberLogin();
  
    cy.intercept('POST', '/activities').as('createActivity');
    cy.intercept('GET', '/users/*/getInstitution').as('getInstitution');
    cy.intercept('PUT', '/activities/*/suspend/**').as('suspendActivityReq');
  
    cy.get('[data-cy="institution"]').click();
    cy.get('[data-cy="activities"]').click();
    cy.wait('@getInstitution');
  
    cy.get('[data-cy="newActivity"]').click();
    cy.get('[data-cy="nameInput"]').type(ACTIVITY_NAME);
    cy.get('[data-cy="regionInput"]').type(REGION);
    cy.get('[data-cy="participantsNumberInput"]').type(NUMBER);
    cy.get('[data-cy="descriptionInput"]').type(DESCRIPTION);
  
    // Compute dates in the future
    cy.get('#applicationDeadlineInput-wrapper').then($el => {
      const vueInstance = $el[0].__vue__;
      vueInstance.$emit('input', '2027-05-10T10:00:00+00:00');
    });
    
    cy.get('#startingDateInput-wrapper').then($el => {
      const vueInstance = $el[0].__vue__;
      vueInstance.$emit('input', '2027-05-15T10:00:00+00:00');
    });
    
    cy.get('#endingDateInput-wrapper').then($el => {
      const vueInstance = $el[0].__vue__;
      vueInstance.$emit('input', '2027-05-20T10:00:00+00:00');
    });
    
    cy.get('[data-cy="saveActivity"]').click();
    cy.wait('@createActivity');
    
    // Suspends activity
    cy.contains('td', ACTIVITY_NAME).parent().as('activityRow');
  
    cy.get('@activityRow').find('[data-cy="suspendButton"]').click();
    cy.get('[data-cy="suspensionReasonInput"]').type(JUSTIFICATION);
    cy.get('[data-cy="suspendActivity"]').click();
    cy.wait('@suspendActivityReq');
    
    // Validates that the activity is now SUSPENDED in the table
    cy.get('@activityRow').should('contain', 'SUSPENDED');
    
    // Navigates to shift management
    cy.intercept('GET', '/activities/*/shifts').as('getShifts');
    cy.get('@activityRow').find('[data-cy="manageShiftsButton"]').click();
    cy.wait('@getShifts');
    
    // Verifies that the new shift button is disabled
    cy.get('[data-cy="newShiftButton"]').should('be.disabled');
  });

	it('error when shift start date is after end date', () => {
    const ACTIVITY_NAME = 'Elderly Assistance';
    const REGION = 'Lisbon';
    const NUMBER = '5';
    const DESCRIPTION = 'Play card games with elderly over 80';

    const LOCATION = 'Lisbon City Centre Hall';
    const PARTICIPANTS_LIMIT = '3';

    cy.demoMemberLogin();

    cy.intercept('POST', '/activities').as('createActivity');
    cy.intercept('GET', '/users/*/getInstitution').as('getInstitution');
    cy.intercept('GET', '/themes/availableThemes').as('availableThemes');

    cy.get('[data-cy="institution"]').click();
    cy.get('[data-cy="activities"]').click();
    cy.wait('@getInstitution');

    cy.get('[data-cy="newActivity"]').click();
    cy.wait('@availableThemes');

    cy.get('[data-cy="nameInput"]').type(ACTIVITY_NAME);
    cy.get('[data-cy="regionInput"]').type(REGION);
    cy.get('[data-cy="participantsNumberInput"]').type(NUMBER);
    cy.get('[data-cy="descriptionInput"]').type(DESCRIPTION);

    cy.get('#applicationDeadlineInput-input').click();
    cy.get('#applicationDeadlineInput-wrapper.date-time-picker').find('.datepicker-day-text').eq(0).click({force: true});
    cy.get('#startingDateInput-input').click();
    cy.get('#startingDateInput-wrapper.date-time-picker').find('.datepicker-day-text').eq(1).click({force: true});
    cy.get('#endingDateInput-input').click();
    cy.get('#endingDateInput-wrapper.date-time-picker').find('.datepicker-day-text').eq(2).click({force: true});

    cy.get('[data-cy="saveActivity"]').click();
    cy.wait('@createActivity');

    cy.intercept('GET', '/activities/*/shifts').as('getShifts');
    cy.intercept('POST', '/activities/*/shift').as('createShift');

    cy.get('[data-cy="manageShiftsButton"]').first().click();
    cy.wait('@getShifts');

    cy.get('[data-cy="newShiftButton"]').click();

    cy.get('[data-cy="locationInput"]').type(LOCATION);
    cy.get('[data-cy="participantsLimitInput"]').type(PARTICIPANTS_LIMIT);

    // set startTime to a later day than endTime
    cy.get('#endTimeInput-input').click();
    cy.get('#endTimeInput-wrapper.date-time-picker').find('.datepicker-day-text').eq(1).click({force: true});
    cy.get('#startTimeInput-input').click();
    cy.get('#startTimeInput-wrapper.date-time-picker').find('.datepicker-day-text').eq(2).click({force: true});

    cy.get('[data-cy="saveShiftButton"]').click().click({ force: true });
    cy.wait('@createShift');

    cy.get('[data-cy="errorMessage"]').should('be.visible');

		cy.get('body').type('{esc}');

    cy.logout();
  });
	
	it('prevents creating shifts when total participants limit exceeds activity limit', () => {   
    const ACTIVITY_NAME = 'Elderly Assistance';
    const REGION = 'Lisbon';
    const ACTIVITY_PARTICIPANTS_LIMIT = '2';
    const DESCRIPTION = 'Play card games with elderly over 80';

    const LOCATION = 'Lisbon City Centre Hall';
    const FIRST_SHIFT_LIMIT = '1';
    const INVALID_SHIFT_LIMIT = '2'; // invalid shift limit, FIRST_SHIFT_LIMIT + 2 exceeds activity limit of ACTIVITY_PARTICIPANTS_LIMIT(2)

    cy.demoMemberLogin();

    cy.intercept('POST', '/activities').as('createActivity');
    cy.intercept('GET', '/users/*/getInstitution').as('getInstitution');
    cy.intercept('GET', '/themes/availableThemes').as('availableThemes');

    cy.get('[data-cy="institution"]').click();
    cy.get('[data-cy="activities"]').click();
    cy.wait('@getInstitution');
    
    // Create a new activity with a max number of participants set to 2
    cy.get('[data-cy="newActivity"]').click();
    cy.wait('@availableThemes');

    cy.get('[data-cy="nameInput"]').type(ACTIVITY_NAME);
    cy.get('[data-cy="regionInput"]').type(REGION);
    cy.get('[data-cy="participantsNumberInput"]').type(ACTIVITY_PARTICIPANTS_LIMIT);
    cy.get('[data-cy="descriptionInput"]').type(DESCRIPTION);

    cy.get('#applicationDeadlineInput-input').click();
    cy.get('#applicationDeadlineInput-wrapper.date-time-picker').find('.datepicker-day-text').eq(0).click({force: true});
    cy.get('#startingDateInput-input').click();
    cy.get('#startingDateInput-wrapper.date-time-picker').find('.datepicker-day-text').eq(1).click({force: true});
    cy.get('#endingDateInput-input').click();
    cy.get('#endingDateInput-wrapper.date-time-picker').find('.datepicker-day-text').eq(3).click({force: true});

    cy.get('[data-cy="saveActivity"]').click();
    cy.wait('@createActivity');

    cy.intercept('GET', '/activities/*/shifts').as('getShifts');
    cy.intercept('POST', '/activities/*/shift').as('createShift');

    cy.get('[data-cy="manageShiftsButton"]').first().click();
    cy.wait('@getShifts');
    
    //create a Shift with a participants limit of 1
    cy.get('[data-cy="newShiftButton"]').click();
    cy.get('[data-cy="locationInput"]').type(LOCATION);
    cy.get('#startTimeInput-input').click();
    cy.get('#startTimeInput-wrapper.date-time-picker').find('.datepicker-day-text').eq(1).click({force: true});
    cy.get('#endTimeInput-input').click();
    cy.get('#endTimeInput-wrapper.date-time-picker').find('.datepicker-day-text').eq(2).click({force: true });
    cy.get('[data-cy="participantsLimitInput"]').type(FIRST_SHIFT_LIMIT);

    cy.get('[data-cy="saveShiftButton"]').click();
    cy.wait('@createShift');
    
    //create a Shift with a participants limit of 2 (invalid, 1+2 exceeds activity limit of 2)
    cy.get('[data-cy="newShiftButton"]').click();
    cy.get('[data-cy="locationInput"]').type(LOCATION);
    cy.get('#startTimeInput-input').click();
    cy.get('#startTimeInput-wrapper.date-time-picker').find('.datepicker-day-text').eq(1).click({force: true});
    cy.get('#endTimeInput-input').click();
    cy.get('#endTimeInput-wrapper.date-time-picker').find('.datepicker-day-text').eq(2).click({force: true });
    cy.get('[data-cy="participantsLimitInput"]').type(INVALID_SHIFT_LIMIT);
    
    //verify that the save button is disabled due to the invalid shift limit
    cy.get('[data-cy="saveShiftButton"]').click().click({ force: true });
    cy.wait('@createShift');

    cy.get('[data-cy="errorMessage"]').should('be.visible');

		cy.get('body').type('{esc}');
    cy.logout();
  });

it('error when shift dates are not within activity dates', () => {
    const ACTIVITY_NAME = 'Elderly Assistance';
    const REGION = 'Lisbon';
    const NUMBER = '5';
    const DESCRIPTION = 'Play card games with elderly over 80';

    const LOCATION = 'Lisbon City Centre Hall';
    const PARTICIPANTS_LIMIT = '3';

    cy.demoMemberLogin();

    cy.intercept('POST', '/activities').as('createActivity');
    cy.intercept('GET', '/users/*/getInstitution').as('getInstitution');
    cy.intercept('GET', '/themes/availableThemes').as('availableThemes');

    cy.get('[data-cy="institution"]').click();
    cy.get('[data-cy="activities"]').click();
    cy.wait('@getInstitution');

    cy.get('[data-cy="newActivity"]').click();
    cy.wait('@availableThemes');

    cy.get('[data-cy="nameInput"]').type(ACTIVITY_NAME);
    cy.get('[data-cy="regionInput"]').type(REGION);
    cy.get('[data-cy="participantsNumberInput"]').type(NUMBER);
    cy.get('[data-cy="descriptionInput"]').type(DESCRIPTION);

    // activity: deadline=eq(0), start=eq(1), end=eq(3)
    cy.get('#applicationDeadlineInput-input').click();
    cy.get('#applicationDeadlineInput-wrapper.date-time-picker').find('.datepicker-day-text').eq(0).click({force: true});
    cy.get('#startingDateInput-input').click();
    cy.get('#startingDateInput-wrapper.date-time-picker').find('.datepicker-day-text').eq(1).click({force: true});
    cy.get('#endingDateInput-input').click();
    cy.get('#endingDateInput-wrapper.date-time-picker').find('.datepicker-day-text').eq(3).click({force: true});

    cy.get('[data-cy="saveActivity"]').click();
    cy.wait('@createActivity');

    cy.intercept('GET', '/activities/*/shifts').as('getShifts');

    cy.get('[data-cy="manageShiftsButton"]').first().click();
    cy.wait('@getShifts');

    // scenario 1: shift start before activity start (eq(0) < activity start eq(1))
    cy.intercept('POST', '/activities/*/shift').as('createShift1');
    cy.get('[data-cy="newShiftButton"]').click();
    
    cy.get('#startTimeInput-input').click();
    cy.get('#startTimeInput-wrapper.date-time-picker').find('.datepicker-day-text').eq(0).click({force: true});
    cy.get('#endTimeInput-input').click();
    cy.get('#endTimeInput-wrapper.date-time-picker').find('.datepicker-day-text').eq(2).click({force: true});
    
    cy.get('[data-cy="locationInput"]').clear().type(LOCATION);
    cy.get('[data-cy="participantsLimitInput"]').clear().type(PARTICIPANTS_LIMIT); 

    cy.get('[data-cy="saveShiftButton"]').click();
    cy.wait('@createShift1');
    
    cy.get('[data-cy="errorMessage"]').should('be.visible');
    cy.get('body').type('{esc}');
    cy.contains('button', 'Close').click();

    // scenario 2: shift end after activity end (eq(4) > activity end eq(3))
    cy.intercept('POST', '/activities/*/shift').as('createShift2');
    cy.get('[data-cy="newShiftButton"]').click();
    
    cy.get('#startTimeInput-input').click();
    cy.get('#startTimeInput-wrapper.date-time-picker').find('.datepicker-day-text').eq(2).click({force: true});
    cy.get('#endTimeInput-input').click();
    cy.get('#endTimeInput-wrapper.date-time-picker').find('.datepicker-day-text').eq(4).click({force: true});
    
    cy.get('[data-cy="locationInput"]').clear().type(LOCATION);
    cy.get('[data-cy="participantsLimitInput"]').clear().type(PARTICIPANTS_LIMIT); 

    cy.get('[data-cy="saveShiftButton"]').click();
    cy.wait('@createShift2');
    
    cy.get('[data-cy="errorMessage"]').should('be.visible');
    cy.get('body').type('{esc}');
    cy.contains('button', 'Close').click();

    // scenario 3: both shift dates outside activity dates (eq(0) and eq(4))
    cy.intercept('POST', '/activities/*/shift').as('createShift3');
    cy.get('[data-cy="newShiftButton"]').click();
    
    cy.get('#startTimeInput-input').click();
    cy.get('#startTimeInput-wrapper.date-time-picker').find('.datepicker-day-text').eq(0).click({force: true});
    cy.get('#endTimeInput-input').click();
    cy.get('#endTimeInput-wrapper.date-time-picker').find('.datepicker-day-text').eq(4).click({force: true});
    
    cy.get('[data-cy="locationInput"]').clear().type(LOCATION);
    cy.get('[data-cy="participantsLimitInput"]').clear().type(PARTICIPANTS_LIMIT); 

    cy.get('[data-cy="saveShiftButton"]').click();
    cy.wait('@createShift3');
    
    cy.get('[data-cy="errorMessage"]').should('be.visible');
    cy.get('body').type('{esc}');
    cy.contains('button', 'Close').click();

    cy.logout();
  });
});