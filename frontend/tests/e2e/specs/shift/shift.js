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
});