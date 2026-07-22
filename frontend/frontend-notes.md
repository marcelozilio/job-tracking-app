# Notas para implementação Angular

## Componentes sugeridos

```text
src/app/
├── core
│   └── services
├── features
│   └── tracking
│       ├── pages
│       ├── components
│       ├── models
│       └── services
└── shared
    └── components
```

## Componentes

- TrackingPageComponent
- JobFilterComponent
- JobExecutionTableComponent
- JobExecutionDetailComponent
- StepTimelineComponent
- StatusBadgeComponent

## Services

- TrackingApiService

## Models

- TrackedJob
- JobExecutionSummary
- JobExecutionDetail
- StepExecutionDetail
- PageResponse
