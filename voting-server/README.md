# voting-server
The Microservices of the voting-server are responsible for receiving, processing and storing the votes in the ballot box.

| Name     | Description    | 
| --------|---------|
| **API Gateway**  | The API Gateway is the main entry point for all communication and integration of the services. This component serves as a proxy and as a filter. All requests reach the rest of the components through this microservice. It does not contain any business logic.    |
| **Certificate Registry** | This service contains the different certificates (Platform Root, Tenant and Admin Board), checks their validity when uploaded, and returns them when requested.  |
| **Message-Broker Orchestrator** | Receives requests for the Control Components and oversees the workload and communication amongst the Control Component nodes at several stages of the election. |
| **Vote Verification** | Verifies that a vote is «cast as intended» by computing the Choice Return Codes corresponding to the encrypted vote with the help of the Control Components. It also performs the second level of vote correctness verification by checking the content of the vote against the rules applicable to the voter. |
| **Voting Workflow** | Responsible for receiving and managing requests from the client. It controls the workflow for the Election Event as well as the status of the voter. |


## Usage
The voting-server microservices are packaged as .war files and deployed in separate TomEE instances.

## Development

```
mvn clean install
```
