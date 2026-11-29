describe('OneStopBank customer landing', () => {
  it('shows secure sign-in and demo disclaimer', () => {
    cy.visit('/');
    cy.contains('OneStopBank').should('be.visible');
    cy.contains('Sign in securely').should('be.visible');
    cy.contains('Illustrative preview').should('be.visible');
  });
});
