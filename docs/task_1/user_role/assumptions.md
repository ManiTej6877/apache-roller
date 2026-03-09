## Assumptions
1. We omitted the security classes from the UML diagram of the user and role subsystem as we feel that they are not the main classes dealing with the main responsibilites of the subsystem.
2. Similarly we are also ignoring sessions classes.
3. We have also removed profilebean class as it is just a DTO class for User.


## Observations
1. The UIAction class as the abstract class is the one which extends structs framework into the application. It is inherited by many classes. struts framework provides default implementation for certain convenience classes commonly used.
2. UserEdit is the class that creates the user object.
3. There are models such as usermanagers, webloggermanager, etc., whose logic is implemented in buisiness folder in JPA...impl files. (files in JPA dir are the ones dealing with database (persistence layer))

## Comments on Design
1. Permission types are well separated: GlobalPermission handles system-wide rights while WeblogPermission handles resource-specific (weblog) rights.
2. UISecurityEnforced together with UIAction provides a consistent pre-execution security hook, which reduces duplicated permission checks in the UI layer.
3. The UI is controller/action-centric: concrete UIAction subclasses (for example Register, Members, UserEdit, MemberResign) form the primary controller surface for user interactions.