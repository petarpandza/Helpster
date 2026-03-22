export * from './project.client.service';
import { ProjectClientService } from './project.client.service';
export * from './ticket.client.service';
import { TicketClientService } from './ticket.client.service';
export * from './user.client.service';
import { UserClientService } from './user.client.service';
export const APIS = [ProjectClientService, TicketClientService, UserClientService];
