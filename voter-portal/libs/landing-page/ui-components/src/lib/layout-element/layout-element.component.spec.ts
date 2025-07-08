/*
 * (c) Copyright 2025 Swiss Post Ltd.
 */

import {MockComponent} from "ng-mocks";
import {EventElementComponent} from '../event-element/event-element.component';
import {LayoutElementComponent} from './layout-element.component';
import {ContentElementComponent} from '../content-element/content-element.component';
import {ComponentFixture, TestBed} from '@angular/core/testing';

describe('LayoutElementComponent', () => {
	let component: LayoutElementComponent;
	let fixture: ComponentFixture<LayoutElementComponent>;

	beforeEach(async () => {
		await TestBed.configureTestingModule({
			imports: [
				LayoutElementComponent,
				MockComponent(ContentElementComponent),
				MockComponent(EventElementComponent)
			]
		}).compileComponents();

		fixture = TestBed.createComponent(LayoutElementComponent);
		component = fixture.componentInstance;
	});

	it('should create the component', () => {
		expect(component).toBeTruthy();
	});

	it('renders ContentElementComponent if layoutElement is a content element', () => {
		component.layoutElement = {
			paragraph: {}
		} as any;
		fixture.detectChanges();
		const contentElement = fixture.nativeElement.querySelector('vp-content-element');
		expect(contentElement).toBeTruthy();
	});

	it('renders EventElementComponent if layoutElement is a event element', () => {
		component.layoutElement = {
			event: {}
		} as any;
		fixture.detectChanges();
		const eventElement = fixture.nativeElement.querySelector('vp-event-element');
		expect(eventElement).toBeTruthy();
	});

	it('throws error if element input is undefined', () => {
		// @ts-expect-error
		component.layoutElement = undefined;
		expect(() => fixture.detectChanges()).toThrow();
	});
});